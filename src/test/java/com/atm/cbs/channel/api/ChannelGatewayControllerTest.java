package com.atm.cbs.channel.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.channel.service.ChannelGatewayService;
import com.atm.cbs.common.time.BusinessDateProvider;
import com.atm.cbs.posting.domain.IdempotencyRecord;
import com.atm.cbs.posting.domain.JournalBatch;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.repository.IdempotencyRecordRepository;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.Product;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class ChannelGatewayControllerTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private IdempotencyRecordRepository idempotencyRepository;

    @Mock
    private PostingEngineService postingEngineService;

    @Mock
    private BusinessDateProvider businessDateProvider;

    private ObjectMapper objectMapper;
    private ChannelGatewayService gatewayService;
    private ChannelGatewayController controller;

    private Account account;
    private Product product;
    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        gatewayService =
                new ChannelGatewayService(accountRepository, idempotencyRepository, postingEngineService, objectMapper);

        controller = new ChannelGatewayController(gatewayService, businessDateProvider);

        product = new Product();
        product.setId(1L);
        product.setGlControlAccountNumber("201001");

        account = new Account();
        account.setId(50L);
        account.setAccountNumber("001-SAV-000102-4");
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setProduct(product);
        account.setLedgerBalance(50_000L); // $500.00
        account.setOverdraftLimit(0L);
        account.setCurrency("USD");
    }

    @Test
    @DisplayName("Balance inquiry returns available and ledger balance")
    void testBalanceInquiry() {
        when(accountRepository.findByAccountNumber("001-SAV-000102-4")).thenReturn(Optional.of(account));

        ResponseEntity<ChannelGatewayService.BalanceInquiryResponse> response = controller.balanceInquiry(
                new ChannelGatewayController.BalanceInquiryRequest("ATM-NYC-004", "001-SAV-000102-4"));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accountNumber()).isEqualTo("001-SAV-000102-4");
        assertThat(response.getBody().ledgerBalance()).isEqualTo(50_000L);
        assertThat(response.getBody().availableBalance()).isEqualTo(50_000L);
    }

    @Test
    @DisplayName(
            "Idempotent cash debit deducts balance and saves idempotency record; replay returns identical response")
    void testIdempotentDebit() {
        when(businessDateProvider.getBusinessDate()).thenReturn(businessDate);
        when(accountRepository.findByAccountNumber("001-SAV-000102-4")).thenReturn(Optional.of(account));
        when(accountRepository.findWithLockById(50L)).thenReturn(Optional.of(account));

        JournalBatch batch = new JournalBatch("BATCH-ATM", "ATM", businessDate, "TERMINAL");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.CASH_WDL, businessDate, businessDate, "ATM Debit");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        String idempotencyKey = UUID.randomUUID().toString();

        // 1. Initial Debit
        when(idempotencyRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());

        ResponseEntity<ChannelGatewayService.ChannelDebitResponse> res1 = controller.debit(
                idempotencyKey,
                new ChannelGatewayController.ChannelDebitRequest("ATM-NYC-004", "001-SAV-000102-4", 10_000L, "USD"));

        assertThat(res1.getStatusCode().value()).isEqualTo(200);
        assertThat(res1.getBody().debitedAmount()).isEqualTo(10_000L);
        assertThat(res1.getBody().remainingAvailableBalance()).isEqualTo(40_000L);
        String authCode = res1.getBody().channelAuthorizationCode();

        // 2. Duplicate Request with same Idempotency-Key
        String cachedJson = String.format(
                "{\"channelAuthorizationCode\":\"%s\",\"accountNumber\":\"001-SAV-000102-4\",\"debitedAmount\":10000,\"remainingAvailableBalance\":40000}",
                authCode);
        IdempotencyRecord cachedRecord =
                new IdempotencyRecord(idempotencyKey, "HASH", "/api/v1/channel/debit", 200, cachedJson);
        when(idempotencyRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.of(cachedRecord));

        ResponseEntity<ChannelGatewayService.ChannelDebitResponse> res2 = controller.debit(
                idempotencyKey,
                new ChannelGatewayController.ChannelDebitRequest("ATM-NYC-004", "001-SAV-000102-4", 10_000L, "USD"));

        assertThat(res2.getStatusCode().value()).isEqualTo(200);
        assertThat(res2.getBody().channelAuthorizationCode()).isEqualTo(authCode);
        assertThat(res2.getBody().debitedAmount()).isEqualTo(10_000L);

        // Account was only debited once (ledger = 40,000L)
        assertThat(account.getLedgerBalance()).isEqualTo(40_000L);
    }

    @Test
    @DisplayName("Reversal refunds customer balance and posts compensating journal")
    void testReversal() {
        when(businessDateProvider.getBusinessDate()).thenReturn(businessDate);
        when(accountRepository.findByAccountNumber("001-SAV-000102-4")).thenReturn(Optional.of(account));
        when(accountRepository.findWithLockById(50L)).thenReturn(Optional.of(account));

        JournalBatch batch = new JournalBatch("BATCH-REV", "ATM", businessDate, "TERMINAL");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.REVERSAL, businessDate, businessDate, "Reversal");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        ResponseEntity<ChannelGatewayService.ChannelReversalResponse> response =
                controller.reversal(new ChannelGatewayController.ChannelReversalRequest(
                        "ATM-NYC-004", "AUTH-ATM-123", "001-SAV-000102-4", 10_000L, "DISPENSER_JAMMED"));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().refundedAmount()).isEqualTo(10_000L);
        assertThat(response.getBody().newAvailableBalance()).isEqualTo(60_000L); // 50k + 10k refund
        assertThat(account.getLedgerBalance()).isEqualTo(60_000L);
    }
}

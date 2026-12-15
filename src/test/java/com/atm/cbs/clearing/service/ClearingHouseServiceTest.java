package com.atm.cbs.clearing.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.clearing.domain.*;
import com.atm.cbs.clearing.repository.ClearingBatchRepository;
import com.atm.cbs.clearing.repository.InterbankTransferRepository;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.JournalBatch;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.Product;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClearingHouseServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ClearingBatchRepository batchRepository;

    @Mock
    private InterbankTransferRepository transferRepository;

    @Mock
    private PostingEngineService postingEngineService;

    @InjectMocks
    private ClearingHouseService clearingHouseService;

    private Account sourceAccount;
    private Account destAccount;
    private Product product;
    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setGlControlAccountNumber("201001");

        sourceAccount = new Account();
        sourceAccount.setId(10L);
        sourceAccount.setAccountNumber("001-SAV-000101-1");
        sourceAccount.setAccountStatus(AccountStatus.ACTIVE);
        sourceAccount.setProduct(product);
        sourceAccount.setLedgerBalance(100_000L); // $1,000.00
        sourceAccount.setOverdraftLimit(0L);

        destAccount = new Account();
        destAccount.setId(20L);
        destAccount.setAccountNumber("001-SAV-000202-2");
        destAccount.setAccountStatus(AccountStatus.ACTIVE);
        destAccount.setProduct(product);
        destAccount.setLedgerBalance(50_000L); // $500.00
        destAccount.setOverdraftLimit(0L);
    }

    @Test
    @DisplayName(
            "Initiate outward transfer debits customer, credits settlement GL 102002, and creates INITIATED transfer")
    void testInitiateOutwardTransferSuccess() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(sourceAccount));
        when(transferRepository.save(any(InterbankTransfer.class))).thenAnswer(i -> {
            InterbankTransfer t = i.getArgument(0);
            t.setId(1L);
            return t;
        });

        JournalBatch batch = new JournalBatch("BATCH-OUT", "CLEARING", businessDate, "SYSTEM");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.TRF_EXT_DR, businessDate, businessDate, "Outward");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        InterbankTransfer transfer = clearingHouseService.initiateOutwardTransfer(
                10L, "ROUT-999-BENEFICIARY", "Alice Beneficiary", "ROUTING-US-01", 20_000L, "USD", businessDate);

        assertThat(transfer.getStatus()).isEqualTo(InterbankTransferStatus.INITIATED);
        assertThat(transfer.getAmount()).isEqualTo(20_000L); // $200.00
        assertThat(sourceAccount.getLedgerBalance()).isEqualTo(80_000L); // $800.00
        verify(accountRepository).save(sourceAccount);

        ArgumentCaptor<PostingEngineService.PostJournalCommand> captor =
                ArgumentCaptor.forClass(PostingEngineService.PostJournalCommand.class);
        verify(postingEngineService).postJournal(captor.capture());

        PostingEngineService.PostJournalCommand cmd = captor.getValue();
        assertThat(cmd.legs()).hasSize(2);
        // Leg 1: DR Customer Account $200.00
        assertThat(cmd.legs().get(0).direction()).isEqualTo(DebitCredit.DEBIT);
        assertThat(cmd.legs().get(0).accountId()).isEqualTo(10L);
        assertThat(cmd.legs().get(0).amount()).isEqualTo(20_000L);
        // Leg 2: CR Clearing Settlement GL 102002 $200.00
        assertThat(cmd.legs().get(1).direction()).isEqualTo(DebitCredit.CREDIT);
        assertThat(cmd.legs().get(1).glAccountNumber()).isEqualTo("102002");
        assertThat(cmd.legs().get(1).amount()).isEqualTo(20_000L);
    }

    @Test
    @DisplayName("Outward transfer fails if account has insufficient available balance")
    void testInitiateOutwardTransferInsufficientFunds() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(sourceAccount));

        assertThatThrownBy(() -> clearingHouseService.initiateOutwardTransfer(
                        10L, "BENEF-1", "Bob", "ROUT-1", 150_000L, "USD", businessDate))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(sourceAccount.getLedgerBalance()).isEqualTo(100_000L); // Unchanged
        verifyNoInteractions(postingEngineService);
    }

    @Test
    @DisplayName("Create outward clearing batch aggregates pending transfers into transmitted batch")
    void testCreateOutwardClearingBatch() {
        InterbankTransfer t1 = new InterbankTransfer(
                "REF-1", sourceAccount, "BEN-1", "Name 1", "ROUT-1", 10_000L, "USD", ClearingDirection.OUTWARD);
        InterbankTransfer t2 = new InterbankTransfer(
                "REF-2", sourceAccount, "BEN-2", "Name 2", "ROUT-2", 30_000L, "USD", ClearingDirection.OUTWARD);

        when(transferRepository.findByDirectionAndStatus(ClearingDirection.OUTWARD, InterbankTransferStatus.INITIATED))
                .thenReturn(List.of(t1, t2));
        when(batchRepository.save(any(ClearingBatch.class))).thenAnswer(i -> {
            ClearingBatch b = i.getArgument(0);
            b.setId(100L);
            return b;
        });

        ClearingBatch batch = clearingHouseService.createOutwardClearingBatch(ClearingCycle.NEFT_HOURLY, businessDate);

        assertThat(batch.getStatus()).isEqualTo(ClearingBatchStatus.TRANSMITTED);
        assertThat(batch.getTotalCount()).isEqualTo(2);
        assertThat(batch.getTotalAmount()).isEqualTo(40_000L);
        assertThat(t1.getStatus()).isEqualTo(InterbankTransferStatus.PENDING_CLEARING);
        assertThat(t2.getStatus()).isEqualTo(InterbankTransferStatus.PENDING_CLEARING);
    }

    @Test
    @DisplayName("Process inward transfer credits destination customer and debits settlement GL 102002")
    void testProcessInwardTransferSuccess() {
        when(accountRepository.findByAccountNumber("001-SAV-000202-2")).thenReturn(Optional.of(destAccount));
        when(transferRepository.save(any(InterbankTransfer.class))).thenAnswer(i -> i.getArgument(0));

        JournalBatch batch = new JournalBatch("BATCH-IN", "CLEARING", businessDate, "SYSTEM");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.TRF_EXT_CR, businessDate, businessDate, "Inward");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        InterbankTransfer transfer = clearingHouseService.processInwardTransfer(
                "IN-REF-001", "001-SAV-000202-2", "Jane Recipient", "SENDING-ROUT-88", 15_000L, "USD", businessDate);

        assertThat(transfer.getStatus()).isEqualTo(InterbankTransferStatus.SETTLED);
        assertThat(destAccount.getLedgerBalance()).isEqualTo(65_000L); // $500 + $150 = $650
        verify(accountRepository).save(destAccount);
    }

    @Test
    @DisplayName("Process inward transfer returns with reason when account not found")
    void testProcessInwardTransferAccountNotFound() {
        when(accountRepository.findByAccountNumber("UNKNOWN-ACC")).thenReturn(Optional.empty());
        when(transferRepository.save(any(InterbankTransfer.class))).thenAnswer(i -> i.getArgument(0));

        InterbankTransfer transfer = clearingHouseService.processInwardTransfer(
                "IN-REF-999", "UNKNOWN-ACC", "Unknown", "ROUT-88", 15_000L, "USD", businessDate);

        assertThat(transfer.getStatus()).isEqualTo(InterbankTransferStatus.RETURNED);
        assertThat(transfer.getReturnReasonCode()).isEqualTo("ACCOUNT_NOT_FOUND");
        verifyNoInteractions(postingEngineService);
    }

    @Test
    @DisplayName("Return outward transfer refunds customer balance and posts reversal journal")
    void testReturnOutwardTransferRefundsCustomer() {
        InterbankTransfer transfer = new InterbankTransfer(
                "OUT-REF-100", sourceAccount, "BEN-X", "Name", "ROUT-X", 20_000L, "USD", ClearingDirection.OUTWARD);
        transfer.setId(50L);
        transfer.setStatus(InterbankTransferStatus.PENDING_CLEARING);

        when(transferRepository.findById(50L)).thenReturn(Optional.of(transfer));
        when(transferRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        JournalBatch batch = new JournalBatch("REFUND-BATCH", "CLEARING", businessDate, "SYSTEM");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.REVERSAL, businessDate, businessDate, "Refund");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        InterbankTransfer returned =
                clearingHouseService.returnOutwardTransfer(50L, "INVALID_BENEFICIARY_ROUTING", businessDate);

        assertThat(returned.getStatus()).isEqualTo(InterbankTransferStatus.RETURNED);
        assertThat(returned.getReturnReasonCode()).isEqualTo("INVALID_BENEFICIARY_ROUTING");
        assertThat(sourceAccount.getLedgerBalance()).isEqualTo(120_000L); // 100k + 20k refund
        verify(accountRepository).save(sourceAccount);
    }
}

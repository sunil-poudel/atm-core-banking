package com.atm.cbs.charges.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.charges.domain.*;
import com.atm.cbs.charges.repository.FeeScheduleRepository;
import com.atm.cbs.charges.repository.FeeWaiverRequestRepository;
import com.atm.cbs.common.exception.MakerCannotBeCheckerException;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.JournalBatch;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.Product;
import java.time.LocalDate;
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
class FeeWaiverServiceTest {

    @Mock
    private FeeWaiverRequestRepository waiverRepository;

    @Mock
    private FeeScheduleRepository feeScheduleRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PostingEngineService postingEngineService;

    @InjectMocks
    private FeeWaiverService feeWaiverService;

    private Account account;
    private Product product;
    private FeeSchedule feeSchedule;
    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setGlControlAccountNumber("201001");

        account = new Account();
        account.setId(10L);
        account.setAccountNumber("001-SAV-000101-1");
        account.setProduct(product);
        account.setLedgerBalance(100_000L); // $1,000.00

        feeSchedule = new FeeSchedule(
                "WIRE-FEE",
                "Wire Transfer Fee",
                FeeType.WIRE_TRANSFER,
                product,
                "402002",
                1_500L, // $15.00
                FeeFrequency.ONE_TIME);
        feeSchedule.setId(50L);
    }

    @Test
    @DisplayName("Submit waiver request creates pending request")
    void testSubmitWaiverRequest() {
        when(feeScheduleRepository.findById(50L)).thenReturn(Optional.of(feeSchedule));
        when(accountRepository.findById(10L)).thenReturn(Optional.of(account));
        when(waiverRepository.save(any(FeeWaiverRequest.class))).thenAnswer(i -> {
            FeeWaiverRequest r = i.getArgument(0);
            r.setId(1L);
            return r;
        });

        FeeWaiverRequest request =
                feeWaiverService.submitWaiverRequest(50L, 10L, 1_500L, "Customer dispute resolution", 101L);

        assertThat(request.getStatus()).isEqualTo(FeeWaiverStatus.PENDING);
        assertThat(request.getWaivedAmount()).isEqualTo(1_500L);
        assertThat(request.getMakerUserId()).isEqualTo(101L);
    }

    @Test
    @DisplayName("Dual control: Maker cannot be checker on waiver approval")
    void testMakerCannotApproveOwnWaiver() {
        FeeWaiverRequest request = new FeeWaiverRequest(feeSchedule, account, 1_500L, "Customer appeal", 101L);
        request.setId(1L);
        when(waiverRepository.findById(1L)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> feeWaiverService.approveWaiverRequest(1L, 101L, businessDate))
                .isInstanceOf(MakerCannotBeCheckerException.class);

        assertThat(request.getStatus()).isEqualTo(FeeWaiverStatus.PENDING);
        verifyNoInteractions(postingEngineService);
    }

    @Test
    @DisplayName("Example 23: Approved waiver refunds customer and executes compensating journal")
    void testApproveWaiverRefundsCustomer() {
        FeeWaiverRequest request = new FeeWaiverRequest(feeSchedule, account, 1_500L, "Customer appeal", 101L);
        request.setId(1L);
        when(waiverRepository.findById(1L)).thenReturn(Optional.of(request));

        JournalBatch batch = new JournalBatch("REFUND-BATCH", "FEE_WAIVER", businessDate, "CHECKER-102");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.REVERSAL, businessDate, businessDate, "Refund");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        FeeWaiverRequest approved = feeWaiverService.approveWaiverRequest(1L, 102L, businessDate);

        assertThat(approved.getStatus()).isEqualTo(FeeWaiverStatus.APPROVED);
        assertThat(approved.getCheckerUserId()).isEqualTo(102L);
        assertThat(approved.getResolvedAt()).isNotNull();

        // Customer account credited with $15.00 refund (100,000 + 1,500 = 101,500)
        assertThat(account.getLedgerBalance()).isEqualTo(101_500L);
        verify(accountRepository).save(account);

        ArgumentCaptor<PostingEngineService.PostJournalCommand> captor =
                ArgumentCaptor.forClass(PostingEngineService.PostJournalCommand.class);
        verify(postingEngineService).postJournal(captor.capture());

        PostingEngineService.PostJournalCommand cmd = captor.getValue();
        assertThat(cmd.legs()).hasSize(2);
        // Leg 1: DR Fee Income contra GL 402002 $15.00
        assertThat(cmd.legs().get(0).direction()).isEqualTo(DebitCredit.DEBIT);
        assertThat(cmd.legs().get(0).glAccountNumber()).isEqualTo("402002");
        assertThat(cmd.legs().get(0).amount()).isEqualTo(1_500L);
        // Leg 2: CR Customer Account $15.00
        assertThat(cmd.legs().get(1).direction()).isEqualTo(DebitCredit.CREDIT);
        assertThat(cmd.legs().get(1).accountId()).isEqualTo(10L);
        assertThat(cmd.legs().get(1).amount()).isEqualTo(1_500L);
    }

    @Test
    @DisplayName("Rejecting waiver request sets REJECTED and does not refund balance")
    void testRejectWaiverRequest() {
        FeeWaiverRequest request = new FeeWaiverRequest(feeSchedule, account, 1_500L, "Customer appeal", 101L);
        request.setId(1L);
        when(waiverRepository.findById(1L)).thenReturn(Optional.of(request));
        when(waiverRepository.save(any(FeeWaiverRequest.class))).thenAnswer(i -> i.getArgument(0));

        FeeWaiverRequest rejected = feeWaiverService.rejectWaiverRequest(1L, 102L, "Does not qualify under policy");

        assertThat(rejected.getStatus()).isEqualTo(FeeWaiverStatus.REJECTED);
        assertThat(rejected.getCheckerUserId()).isEqualTo(102L);
        assertThat(account.getLedgerBalance()).isEqualTo(100_000L); // Unchanged
        verify(accountRepository, never()).save(any());
        verifyNoInteractions(postingEngineService);
    }
}

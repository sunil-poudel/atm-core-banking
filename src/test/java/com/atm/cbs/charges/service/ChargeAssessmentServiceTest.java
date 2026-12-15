package com.atm.cbs.charges.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.charges.domain.*;
import com.atm.cbs.charges.repository.FeeScheduleRepository;
import com.atm.cbs.charges.repository.FeeWaiverRequestRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.JournalBatch;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.Product;
import java.time.LocalDate;
import java.util.List;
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
class ChargeAssessmentServiceTest {

    @Mock
    private FeeScheduleRepository feeScheduleRepository;

    @Mock
    private FeeWaiverRequestRepository waiverRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PostingEngineService postingEngineService;

    @InjectMocks
    private ChargeAssessmentService chargeAssessmentService;

    private Account account;
    private Product product;
    private FeeSchedule maintFee;
    private FeeSchedule minBalFee;
    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setGlControlAccountNumber("201001");
        product.setMinimumBalance(10_000L); // $100.00 min balance

        account = new Account();
        account.setId(10L);
        account.setAccountNumber("001-SAV-000101-1");
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setProduct(product);
        account.setLedgerBalance(50_000L); // $500.00

        maintFee = new FeeSchedule(
                "FEE-MAINT-MO",
                "Monthly Maintenance Fee",
                FeeType.ACCOUNT_MAINTENANCE,
                product,
                "402001",
                500L, // $5.00
                FeeFrequency.MONTHLY);
        maintFee.setId(101L);

        minBalFee = new FeeSchedule(
                "FEE-LOW-BAL",
                "Below Minimum Balance Fee",
                FeeType.BELOW_MIN_BALANCE,
                product,
                "402001",
                1_000L, // $10.00
                FeeFrequency.MONTHLY);
        minBalFee.setId(102L);
    }

    @Test
    @DisplayName("Example 22: Monthly maintenance fee of $5.00 is deducted and posted to 402001")
    void testAssessMaintenanceFee() {
        when(feeScheduleRepository.findByProductIdAndFeeTypeAndIsActiveTrue(1L, FeeType.ACCOUNT_MAINTENANCE))
                .thenReturn(List.of(maintFee));
        when(waiverRepository.findByAccountIdAndFeeScheduleIdAndStatus(10L, 101L, FeeWaiverStatus.APPROVED))
                .thenReturn(List.of());

        JournalBatch batch = new JournalBatch("FEE-BATCH", "CHARGES", businessDate, "SYSTEM");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.FEE_MAINT, businessDate, businessDate, "Fee");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        long assessed = chargeAssessmentService.assessMaintenanceFee(account, businessDate);

        assertThat(assessed).isEqualTo(500L);
        assertThat(account.getLedgerBalance()).isEqualTo(49_500L); // $495.00
        verify(accountRepository).save(account);

        ArgumentCaptor<PostingEngineService.PostJournalCommand> captor =
                ArgumentCaptor.forClass(PostingEngineService.PostJournalCommand.class);
        verify(postingEngineService).postJournal(captor.capture());

        PostingEngineService.PostJournalCommand cmd = captor.getValue();
        assertThat(cmd.legs()).hasSize(2);
        // Leg 1: DR Customer Account $5.00
        assertThat(cmd.legs().get(0).direction()).isEqualTo(DebitCredit.DEBIT);
        assertThat(cmd.legs().get(0).accountId()).isEqualTo(10L);
        assertThat(cmd.legs().get(0).amount()).isEqualTo(500L);
        // Leg 2: CR Fee Income GL 402001 $5.00
        assertThat(cmd.legs().get(1).direction()).isEqualTo(DebitCredit.CREDIT);
        assertThat(cmd.legs().get(1).glAccountNumber()).isEqualTo("402001");
        assertThat(cmd.legs().get(1).amount()).isEqualTo(500L);
    }

    @Test
    @DisplayName("Assess below-minimum balance fee when ledger balance falls below threshold")
    void testAssessBelowMinBalanceFee() {
        account.setLedgerBalance(5_000L); // $50.00, below $100.00 min balance

        when(feeScheduleRepository.findByProductIdAndFeeTypeAndIsActiveTrue(1L, FeeType.BELOW_MIN_BALANCE))
                .thenReturn(List.of(minBalFee));
        when(waiverRepository.findByAccountIdAndFeeScheduleIdAndStatus(10L, 102L, FeeWaiverStatus.APPROVED))
                .thenReturn(List.of());

        JournalBatch batch = new JournalBatch("FEE-BATCH", "CHARGES", businessDate, "SYSTEM");
        JournalEntry entry = new JournalEntry(
                batch, UUID.randomUUID().toString(), TransactionCode.FEE_MAINT, businessDate, businessDate, "Fee");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        long assessed = chargeAssessmentService.assessBelowMinBalanceFee(account, businessDate);

        assertThat(assessed).isEqualTo(1_000L); // $10.00 fee
        assertThat(account.getLedgerBalance()).isEqualTo(4_000L); // $40.00 remaining
        verify(accountRepository).save(account);
    }

    @Test
    @DisplayName("No fee assessed when ledger balance meets or exceeds minimum balance")
    void testNoFeeWhenBalanceAboveMinimum() {
        account.setLedgerBalance(15_000L); // $150.00 >= $100.00 min balance

        long assessed = chargeAssessmentService.assessBelowMinBalanceFee(account, businessDate);

        assertThat(assessed).isEqualTo(0L);
        assertThat(account.getLedgerBalance()).isEqualTo(15_000L);
        verifyNoInteractions(postingEngineService);
    }

    @Test
    @DisplayName("Approved fee waiver skips fee deduction and keeps ledger balance unchanged")
    void testFeeWaivedSkipsDeduction() {
        when(feeScheduleRepository.findByProductIdAndFeeTypeAndIsActiveTrue(1L, FeeType.ACCOUNT_MAINTENANCE))
                .thenReturn(List.of(maintFee));

        FeeWaiverRequest approvedWaiver = new FeeWaiverRequest(maintFee, account, 500L, "Loyalty customer", 100L);
        approvedWaiver.setStatus(FeeWaiverStatus.APPROVED);
        when(waiverRepository.findByAccountIdAndFeeScheduleIdAndStatus(10L, 101L, FeeWaiverStatus.APPROVED))
                .thenReturn(List.of(approvedWaiver));

        long assessed = chargeAssessmentService.assessMaintenanceFee(account, businessDate);

        assertThat(assessed).isEqualTo(0L);
        assertThat(account.getLedgerBalance()).isEqualTo(50_000L); // Unchanged
        verify(accountRepository, never()).save(any());
        verifyNoInteractions(postingEngineService);
    }
}

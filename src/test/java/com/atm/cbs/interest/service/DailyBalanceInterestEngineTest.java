package com.atm.cbs.interest.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.interest.domain.InterestCapitalizationResult;
import com.atm.cbs.posting.domain.JournalBatch;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.CompoundingFrequency;
import com.atm.cbs.product.domain.DayCountConvention;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.ProductType;
import com.atm.cbs.product.repository.ProductRepository;
import com.atm.cbs.product.service.RateVersioningService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DailyBalanceInterestEngineTest {

    @Mock
    private RateVersioningService rateVersioningService;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private PostingEngineService postingEngineService;

    private TdsCalculatorService tdsCalculatorService;

    private DailyBalanceInterestEngine interestEngine;

    private Product savingsProduct;
    private Account testAccount;
    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);

    @BeforeEach
    void setUp() {
        tdsCalculatorService = new TdsCalculatorService();
        interestEngine = new DailyBalanceInterestEngine(
                rateVersioningService,
                tdsCalculatorService,
                accountRepository,
                productRepository,
                postingEngineService);

        savingsProduct = new Product(
                "SAV-REG",
                "Regular Savings",
                ProductType.SAVINGS,
                "USD",
                "201001",
                "501001",
                "202001",
                DayCountConvention.ACTUAL_365,
                CompoundingFrequency.MONTHLY,
                10_000L,
                730,
                false,
                0L,
                new BigDecimal("10.00"));
        savingsProduct.setId(1L);

        testAccount = new Account();
        testAccount.setId(10L);
        testAccount.setAccountNumber("001-SAV-000107-8");
        testAccount.setProduct(savingsProduct);
        testAccount.setAccountStatus(AccountStatus.ACTIVE);
        testAccount.setLedgerBalance(3_650_000L); // $36,500.00
        testAccount.setAccruedInterestPayable(0L);
    }

    @Test
    @DisplayName(
            "Example 14 fixed vector: $36,500.00 at 4.00% Actual/365 produces exactly 400 minor units ($4.00) daily")
    void testExample14FixedVector() {
        // Annual interest for 3,650,000 at 4.00% is 146,000 minor units
        when(rateVersioningService.calculateAnnualInterest(1L, businessDate, 3_650_000L))
                .thenReturn(new BigDecimal("146000.0000"));

        long dailyInterest = interestEngine.calculateDailyInterest(3_650_000L, savingsProduct, businessDate);

        assertThat(dailyInterest).isEqualTo(400L); // Exactly $4.00
    }

    @Test
    @DisplayName(
            "Example 15 fixed vector: Progressive slabs on $60,000.00 produces exactly 658 minor units ($6.58) daily")
    void testExample15FixedVector() {
        // From Example 15: Tier 1 (10k @ 3%), Tier 2 (40k @ 4%), Tier 3 (10k @ 5%) = $2,400.00 = 240,000 minor units
        when(rateVersioningService.calculateAnnualInterest(1L, businessDate, 6_000_000L))
                .thenReturn(new BigDecimal("240000.0000"));

        long dailyInterest = interestEngine.calculateDailyInterest(6_000_000L, savingsProduct, businessDate);

        // 240,000 / 365 = 657.534 -> rounded HALF_UP is 658 minor units ($6.58)
        assertThat(dailyInterest).isEqualTo(658L);
    }

    @Test
    @DisplayName("Actual/360 and 30/360 conventions divide by 360")
    void testActual360Convention() {
        savingsProduct.setDayCountConvention(DayCountConvention.ACTUAL_360);
        when(rateVersioningService.calculateAnnualInterest(1L, businessDate, 3_600_000L))
                .thenReturn(new BigDecimal("180000.0000"));

        long dailyInterest = interestEngine.calculateDailyInterest(3_600_000L, savingsProduct, businessDate);

        assertThat(dailyInterest).isEqualTo(500L);
    }

    @Test
    @DisplayName("Accrue daily interest posts balanced journal and increments account accrued interest payable")
    void testAccrueDailyInterestForAccount() {
        when(rateVersioningService.calculateAnnualInterest(1L, businessDate, 3_650_000L))
                .thenReturn(new BigDecimal("146000.0000"));

        JournalBatch batch = new JournalBatch("BATCH-001", "EOD_BATCH", businessDate, "SYSTEM_EOD");
        JournalEntry entry = new JournalEntry(
                batch,
                UUID.randomUUID().toString(),
                com.atm.cbs.posting.domain.TransactionCode.INT_ACCRUAL,
                businessDate,
                businessDate,
                "Daily accrual");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        long accrued = interestEngine.accrueDailyInterestForAccount(testAccount, savingsProduct, businessDate);

        assertThat(accrued).isEqualTo(400L);
        assertThat(testAccount.getAccruedInterestPayable()).isEqualTo(400L);
        verify(accountRepository).save(testAccount);

        ArgumentCaptor<PostingEngineService.PostJournalCommand> captor =
                ArgumentCaptor.forClass(PostingEngineService.PostJournalCommand.class);
        verify(postingEngineService).postJournal(captor.capture());

        PostingEngineService.PostJournalCommand cmd = captor.getValue();
        assertThat(cmd.legs()).hasSize(2);
        // Leg 1: DR 501001 400
        assertThat(cmd.legs().get(0).direction()).isEqualTo(com.atm.cbs.posting.domain.DebitCredit.DEBIT);
        assertThat(cmd.legs().get(0).amount()).isEqualTo(400L);
        assertThat(cmd.legs().get(0).glAccountNumber()).isEqualTo("501001");
        // Leg 2: CR 202001 400
        assertThat(cmd.legs().get(1).direction()).isEqualTo(com.atm.cbs.posting.domain.DebitCredit.CREDIT);
        assertThat(cmd.legs().get(1).amount()).isEqualTo(400L);
        assertThat(cmd.legs().get(1).glAccountNumber()).isEqualTo("202001");
    }

    @Test
    @DisplayName("Monthly interest capitalization credits net interest, withholds TDS, and zeroes accrued payable")
    void testCapitalizeInterestForAccount() {
        testAccount.setLedgerBalance(100_000L);
        testAccount.setAccruedInterestPayable(12_000L); // Example 16: $120.00 gross

        JournalBatch batch = new JournalBatch("CAP-BATCH", "EOD_BATCH", businessDate, "SYSTEM_EOD");
        JournalEntry entry = new JournalEntry(
                batch,
                UUID.randomUUID().toString(),
                com.atm.cbs.posting.domain.TransactionCode.INT_CAPITALIZE,
                businessDate,
                businessDate,
                "Capitalization");
        when(postingEngineService.postJournal(any())).thenReturn(entry);

        InterestCapitalizationResult result =
                interestEngine.capitalizeInterestForAccount(testAccount, savingsProduct, businessDate);

        assertThat(result.grossInterest()).isEqualTo(12_000L);
        assertThat(result.tdsAmount()).isEqualTo(1_200L); // 10% TDS
        assertThat(result.netInterest()).isEqualTo(10_800L); // $108.00 net

        // Customer ledger increased by net interest
        assertThat(testAccount.getLedgerBalance()).isEqualTo(110_800L);
        // Accrued interest payable reset to zero
        assertThat(testAccount.getAccruedInterestPayable()).isEqualTo(0L);

        ArgumentCaptor<PostingEngineService.PostJournalCommand> captor =
                ArgumentCaptor.forClass(PostingEngineService.PostJournalCommand.class);
        verify(postingEngineService).postJournal(captor.capture());

        PostingEngineService.PostJournalCommand cmd = captor.getValue();
        assertThat(cmd.legs()).hasSize(3);
        // Leg 1: DR 202001 gross 12000
        assertThat(cmd.legs().get(0).direction()).isEqualTo(com.atm.cbs.posting.domain.DebitCredit.DEBIT);
        assertThat(cmd.legs().get(0).amount()).isEqualTo(12_000L);
        // Leg 2: CR Customer 10800
        assertThat(cmd.legs().get(1).direction()).isEqualTo(com.atm.cbs.posting.domain.DebitCredit.CREDIT);
        assertThat(cmd.legs().get(1).amount()).isEqualTo(10_800L);
        // Leg 3: CR 203001 TDS 1200
        assertThat(cmd.legs().get(2).direction()).isEqualTo(com.atm.cbs.posting.domain.DebitCredit.CREDIT);
        assertThat(cmd.legs().get(2).amount()).isEqualTo(1_200L);
    }
}

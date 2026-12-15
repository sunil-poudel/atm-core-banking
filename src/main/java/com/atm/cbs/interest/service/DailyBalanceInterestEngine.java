package com.atm.cbs.interest.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.interest.domain.InterestCapitalizationResult;
import com.atm.cbs.interest.domain.TdsBreakdown;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.DayCountConvention;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.repository.ProductRepository;
import com.atm.cbs.product.service.RateVersioningService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DailyBalanceInterestEngine {

    private static final String DEFAULT_INTEREST_EXPENSE_GL = "501001";
    private static final String DEFAULT_INTEREST_PAYABLE_GL = "202001";
    private static final String DEFAULT_TDS_PAYABLE_GL = "203001";

    private final RateVersioningService rateVersioningService;
    private final TdsCalculatorService tdsCalculatorService;
    private final AccountRepository accountRepository;
    private final ProductRepository productRepository;
    private final PostingEngineService postingEngineService;

    public DailyBalanceInterestEngine(
            RateVersioningService rateVersioningService,
            TdsCalculatorService tdsCalculatorService,
            AccountRepository accountRepository,
            ProductRepository productRepository,
            PostingEngineService postingEngineService) {
        this.rateVersioningService = rateVersioningService;
        this.tdsCalculatorService = tdsCalculatorService;
        this.accountRepository = accountRepository;
        this.productRepository = productRepository;
        this.postingEngineService = postingEngineService;
    }

    public long calculateDailyInterest(long balance, Product product, LocalDate asOfDate) {
        if (balance <= 0 || product == null) {
            return 0L;
        }

        BigDecimal annualInterest = rateVersioningService.calculateAnnualInterest(product.getId(), asOfDate, balance);
        if (annualInterest.compareTo(BigDecimal.ZERO) <= 0) {
            return 0L;
        }

        BigDecimal divisor = getDayCountDivisor(product.getDayCountConvention());
        return annualInterest.divide(divisor, 0, RoundingMode.HALF_UP).longValue();
    }

    private BigDecimal getDayCountDivisor(DayCountConvention convention) {
        if (convention == null) {
            return new BigDecimal("365");
        }
        return switch (convention) {
            case ACTUAL_365 -> new BigDecimal("365");
            case ACTUAL_360, THIRTY_360 -> new BigDecimal("360");
        };
    }

    @Transactional
    public long accrueDailyInterestForAccount(Account account, Product product, LocalDate businessDate) {
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            return 0L;
        }

        long dailyAccrual = calculateDailyInterest(account.getLedgerBalance(), product, businessDate);
        if (dailyAccrual <= 0) {
            return 0L;
        }

        account.setAccruedInterestPayable(account.getAccruedInterestPayable() + dailyAccrual);
        accountRepository.save(account);

        String expenseGl = product.getInterestExpenseGlNumber() != null
                ? product.getInterestExpenseGlNumber()
                : DEFAULT_INTEREST_EXPENSE_GL;
        String payableGl = product.getInterestPayableGlNumber() != null
                ? product.getInterestPayableGlNumber()
                : DEFAULT_INTEREST_PAYABLE_GL;

        String batchRef = "ACCRUAL-" + account.getAccountNumber() + "-" + businessDate;
        List<PostingEngineService.LegInstruction> legs = List.of(
                new PostingEngineService.LegInstruction(
                        null, expenseGl, DebitCredit.DEBIT, dailyAccrual, "Daily interest expense accrual"),
                new PostingEngineService.LegInstruction(
                        null, payableGl, DebitCredit.CREDIT, dailyAccrual, "Daily interest payable accrual"));

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                batchRef,
                "EOD_BATCH",
                businessDate,
                businessDate,
                TransactionCode.INT_ACCRUAL,
                "Daily interest accrual for account " + account.getAccountNumber(),
                "SYSTEM_EOD",
                legs));

        return dailyAccrual;
    }

    @Transactional
    public InterestCapitalizationResult capitalizeInterestForAccount(
            Account account, Product product, LocalDate businessDate) {
        long grossInterest = account.getAccruedInterestPayable();
        if (grossInterest <= 0) {
            return new InterestCapitalizationResult(account.getId(), 0L, 0L, 0L, null);
        }

        TdsBreakdown breakdown =
                tdsCalculatorService.calculateNetInterest(grossInterest, product.getTdsRatePercentage());

        account.setLedgerBalance(account.getLedgerBalance() + breakdown.netInterest());
        account.setAccruedInterestPayable(0L);
        accountRepository.save(account);

        String payableGl = product.getInterestPayableGlNumber() != null
                ? product.getInterestPayableGlNumber()
                : DEFAULT_INTEREST_PAYABLE_GL;
        String customerGl = product.getGlControlAccountNumber();

        String batchRef = "CAP-" + account.getAccountNumber() + "-" + businessDate + "-"
                + UUID.randomUUID().toString().substring(0, 8);
        List<PostingEngineService.LegInstruction> legs = new ArrayList<>();

        // Debit Accrued Interest Payable for gross amount
        legs.add(new PostingEngineService.LegInstruction(
                null, payableGl, DebitCredit.DEBIT, grossInterest, "Interest capitalization gross debit"));

        // Credit Customer Account for net interest
        legs.add(new PostingEngineService.LegInstruction(
                account.getId(), customerGl, DebitCredit.CREDIT, breakdown.netInterest(), "Net interest credited"));

        // Credit TDS Tax Payable if withholding tax applies
        if (breakdown.tdsAmount() > 0) {
            legs.add(new PostingEngineService.LegInstruction(
                    null, DEFAULT_TDS_PAYABLE_GL, DebitCredit.CREDIT, breakdown.tdsAmount(), "Statutory TDS withheld"));
        }

        JournalEntry entry = postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                batchRef,
                "EOD_BATCH",
                businessDate,
                businessDate,
                TransactionCode.INT_CAPITALIZE,
                "Monthly interest capitalization for " + account.getAccountNumber(),
                "SYSTEM_EOD",
                legs));

        return new InterestCapitalizationResult(
                account.getId(),
                grossInterest,
                breakdown.tdsAmount(),
                breakdown.netInterest(),
                entry.getBatch().getBatchReference());
    }

    @Transactional
    public long accrueDailyInterestBatch(LocalDate businessDate) {
        List<Account> accounts = accountRepository.findAll();
        long totalAccrued = 0L;

        for (Account account : accounts) {
            if (account.getAccountStatus() != AccountStatus.ACTIVE) {
                continue;
            }
            Product product = account.getProduct();
            if (product != null && account.getLedgerBalance() > 0) {
                totalAccrued += accrueDailyInterestForAccount(account, product, businessDate);
            }
        }

        return totalAccrued;
    }

    @Transactional
    public List<InterestCapitalizationResult> capitalizeInterestBatch(LocalDate businessDate) {
        List<Account> accounts = accountRepository.findAll();
        List<InterestCapitalizationResult> results = new ArrayList<>();

        for (Account account : accounts) {
            if (account.getAccountStatus() != AccountStatus.ACTIVE || account.getAccruedInterestPayable() <= 0) {
                continue;
            }
            Product product = account.getProduct();
            if (product != null) {
                results.add(capitalizeInterestForAccount(account, product, businessDate));
            }
        }

        return results;
    }
}

package com.atm.cbs.ledger.service;

import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.GlCategory;
import com.atm.cbs.ledger.repository.GlAccountRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.repository.PostingLegRepository;
import com.atm.cbs.reconciliation.domain.FinancialReports.*;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class FinancialReportService {

    private final GlAccountRepository glAccountRepository;
    private final PostingLegRepository postingLegRepository;

    public FinancialReportService(GlAccountRepository glAccountRepository, PostingLegRepository postingLegRepository) {
        this.glAccountRepository = glAccountRepository;
        this.postingLegRepository = postingLegRepository;
    }

    public TrialBalanceReport generateTrialBalance(LocalDate asOfDate) {
        List<GlAccount> accounts = new ArrayList<>(glAccountRepository.findAll());
        accounts.sort(Comparator.comparing(GlAccount::getGlCode));

        Map<String, Map<DebitCredit, Long>> sums = loadSumsAsOfDate(asOfDate);

        List<GlLineItem> lineItems = new ArrayList<>();
        long totalDebit = 0L;
        long totalCredit = 0L;

        for (GlAccount account : accounts) {
            String glCode = account.getGlCode();
            Map<DebitCredit, Long> accountSums = sums.getOrDefault(glCode, Collections.emptyMap());
            long debitSum = accountSums.getOrDefault(DebitCredit.DEBIT, 0L);
            long creditSum = accountSums.getOrDefault(DebitCredit.CREDIT, 0L);

            long debitBalance = 0L;
            long creditBalance = 0L;

            if (debitSum > creditSum) {
                debitBalance = debitSum - creditSum;
            } else if (creditSum > debitSum) {
                creditBalance = creditSum - debitSum;
            }

            totalDebit += debitBalance;
            totalCredit += creditBalance;

            lineItems.add(new GlLineItem(
                    glCode, account.getAccountName(), account.getCategory(), debitBalance, creditBalance));
        }

        boolean isBalanced = (totalDebit == totalCredit);
        return new TrialBalanceReport(asOfDate, lineItems, totalDebit, totalCredit, isBalanced);
    }

    public BalanceSheetReport generateBalanceSheet(LocalDate asOfDate) {
        List<GlAccount> accounts = new ArrayList<>(glAccountRepository.findAll());
        accounts.sort(Comparator.comparing(GlAccount::getGlCode));

        Map<String, Map<DebitCredit, Long>> sums = loadSumsAsOfDate(asOfDate);

        List<GlLineItem> assetLines = new ArrayList<>();
        List<GlLineItem> liabilityLines = new ArrayList<>();
        List<GlLineItem> equityLines = new ArrayList<>();

        long totalAssets = 0L;
        long totalLiabilities = 0L;
        long totalEquity = 0L;
        long totalRevenue = 0L;
        long totalExpense = 0L;

        for (GlAccount account : accounts) {
            String glCode = account.getGlCode();
            Map<DebitCredit, Long> accountSums = sums.getOrDefault(glCode, Collections.emptyMap());
            long debitSum = accountSums.getOrDefault(DebitCredit.DEBIT, 0L);
            long creditSum = accountSums.getOrDefault(DebitCredit.CREDIT, 0L);

            switch (account.getCategory()) {
                case ASSET -> {
                    long netBalance = debitSum - creditSum;
                    totalAssets += netBalance;
                    assetLines.add(new GlLineItem(
                            glCode,
                            account.getAccountName(),
                            account.getCategory(),
                            Math.max(0L, netBalance),
                            Math.max(0L, -netBalance)));
                }
                case LIABILITY -> {
                    long netBalance = creditSum - debitSum;
                    totalLiabilities += netBalance;
                    liabilityLines.add(new GlLineItem(
                            glCode,
                            account.getAccountName(),
                            account.getCategory(),
                            Math.max(0L, -netBalance),
                            Math.max(0L, netBalance)));
                }
                case EQUITY -> {
                    long netBalance = creditSum - debitSum;
                    totalEquity += netBalance;
                    equityLines.add(new GlLineItem(
                            glCode,
                            account.getAccountName(),
                            account.getCategory(),
                            Math.max(0L, -netBalance),
                            Math.max(0L, netBalance)));
                }
                case REVENUE -> {
                    long netBalance = creditSum - debitSum;
                    totalRevenue += netBalance;
                }
                case EXPENSE -> {
                    long netBalance = debitSum - creditSum;
                    totalExpense += netBalance;
                }
            }
        }

        long retainedEarnings = totalRevenue - totalExpense;
        boolean isBalanced = (totalAssets == (totalLiabilities + totalEquity + retainedEarnings));

        BalanceSheetSection assetsSection = new BalanceSheetSection("Assets", assetLines, totalAssets);
        BalanceSheetSection liabilitiesSection =
                new BalanceSheetSection("Liabilities", liabilityLines, totalLiabilities);
        BalanceSheetSection equitySection = new BalanceSheetSection("Equity", equityLines, totalEquity);

        return new BalanceSheetReport(
                asOfDate,
                assetsSection,
                liabilitiesSection,
                equitySection,
                totalAssets,
                totalLiabilities,
                totalEquity,
                retainedEarnings,
                isBalanced);
    }

    public ProfitAndLossReport generateProfitAndLoss(LocalDate fromDate, LocalDate toDate) {
        List<GlAccount> accounts = new ArrayList<>(glAccountRepository.findAll());
        accounts.sort(Comparator.comparing(GlAccount::getGlCode));

        Map<String, Map<DebitCredit, Long>> sums = loadSumsBetweenDates(fromDate, toDate);

        List<GlLineItem> revenueLines = new ArrayList<>();
        List<GlLineItem> expenseLines = new ArrayList<>();

        long totalRevenue = 0L;
        long totalExpense = 0L;

        for (GlAccount account : accounts) {
            String glCode = account.getGlCode();
            Map<DebitCredit, Long> accountSums = sums.getOrDefault(glCode, Collections.emptyMap());
            long debitSum = accountSums.getOrDefault(DebitCredit.DEBIT, 0L);
            long creditSum = accountSums.getOrDefault(DebitCredit.CREDIT, 0L);

            if (account.getCategory() == GlCategory.REVENUE) {
                long netBalance = creditSum - debitSum;
                totalRevenue += netBalance;
                revenueLines.add(new GlLineItem(
                        glCode,
                        account.getAccountName(),
                        account.getCategory(),
                        Math.max(0L, -netBalance),
                        Math.max(0L, netBalance)));
            } else if (account.getCategory() == GlCategory.EXPENSE) {
                long netBalance = debitSum - creditSum;
                totalExpense += netBalance;
                expenseLines.add(new GlLineItem(
                        glCode,
                        account.getAccountName(),
                        account.getCategory(),
                        Math.max(0L, netBalance),
                        Math.max(0L, -netBalance)));
            }
        }

        long netIncome = totalRevenue - totalExpense;
        return new ProfitAndLossReport(
                fromDate, toDate, revenueLines, expenseLines, totalRevenue, totalExpense, netIncome);
    }

    private Map<String, Map<DebitCredit, Long>> loadSumsAsOfDate(LocalDate asOfDate) {
        List<Object[]> rawRows = postingLegRepository.sumAmountByGlAccountAndDirectionAsOfDate(asOfDate);
        return parseSums(rawRows);
    }

    private Map<String, Map<DebitCredit, Long>> loadSumsBetweenDates(LocalDate fromDate, LocalDate toDate) {
        List<Object[]> rawRows = postingLegRepository.sumAmountByGlAccountAndDirectionBetweenDates(fromDate, toDate);
        return parseSums(rawRows);
    }

    private Map<String, Map<DebitCredit, Long>> parseSums(List<Object[]> rawRows) {
        Map<String, Map<DebitCredit, Long>> map = new HashMap<>();
        for (Object[] row : rawRows) {
            String glCode = (String) row[0];
            DebitCredit direction = (DebitCredit) row[1];
            Long sum = ((Number) row[2]).longValue();
            map.computeIfAbsent(glCode, k -> new EnumMap<>(DebitCredit.class)).put(direction, sum);
        }
        return map;
    }
}

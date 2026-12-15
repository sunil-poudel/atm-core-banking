package com.atm.cbs.reconciliation.domain;

import com.atm.cbs.ledger.domain.GlCategory;
import java.time.LocalDate;
import java.util.List;

public final class FinancialReports {

    private FinancialReports() {}

    public record GlLineItem(
            String glCode, String glName, GlCategory category, long debitBalance, long creditBalance) {}

    public record TrialBalanceReport(
            LocalDate asOfDate, List<GlLineItem> lineItems, long totalDebit, long totalCredit, boolean isBalanced) {}

    public record BalanceSheetSection(String sectionName, List<GlLineItem> lineItems, long totalMinorUnits) {}

    public record BalanceSheetReport(
            LocalDate asOfDate,
            BalanceSheetSection assets,
            BalanceSheetSection liabilities,
            BalanceSheetSection equity,
            long totalAssets,
            long totalLiabilities,
            long totalEquity,
            long retainedEarnings,
            boolean isBalanced) {}

    public record ProfitAndLossReport(
            LocalDate fromDate,
            LocalDate toDate,
            List<GlLineItem> revenues,
            List<GlLineItem> expenses,
            long totalRevenue,
            long totalExpense,
            long netIncome) {}
}

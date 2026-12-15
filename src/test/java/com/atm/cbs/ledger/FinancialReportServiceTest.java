package com.atm.cbs.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.GlCategory;
import com.atm.cbs.ledger.domain.NormalBalance;
import com.atm.cbs.ledger.repository.GlAccountRepository;
import com.atm.cbs.ledger.service.FinancialReportService;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.repository.PostingLegRepository;
import com.atm.cbs.reconciliation.domain.FinancialReports.BalanceSheetReport;
import com.atm.cbs.reconciliation.domain.FinancialReports.ProfitAndLossReport;
import com.atm.cbs.reconciliation.domain.FinancialReports.TrialBalanceReport;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FinancialReportServiceTest {

    @Mock
    private GlAccountRepository glAccountRepository;

    @Mock
    private PostingLegRepository postingLegRepository;

    @InjectMocks
    private FinancialReportService reportService;

    private final LocalDate asOfDate = LocalDate.of(2026, 10, 24);
    private List<GlAccount> mockAccounts;

    @BeforeEach
    void setUp() {
        mockAccounts = List.of(
                new GlAccount("101001", "Cash in Hand", GlCategory.ASSET, NormalBalance.DEBIT, "100000", false),
                new GlAccount(
                        "201001",
                        "Savings Deposit Control",
                        GlCategory.LIABILITY,
                        NormalBalance.CREDIT,
                        "200000",
                        true),
                new GlAccount(
                        "202001",
                        "Accrued Interest Payable",
                        GlCategory.LIABILITY,
                        NormalBalance.CREDIT,
                        "200000",
                        false),
                new GlAccount("301001", "Common Stock", GlCategory.EQUITY, NormalBalance.CREDIT, "300000", false),
                new GlAccount("401001", "Fee Income", GlCategory.REVENUE, NormalBalance.CREDIT, "400000", false),
                new GlAccount("501001", "Interest Expense", GlCategory.EXPENSE, NormalBalance.DEBIT, "500000", false));

        when(glAccountRepository.findAll()).thenReturn(mockAccounts);
    }

    @Test
    @DisplayName("Trial Balance strictly proves double-entry balance: sum(DR) == sum(CR)")
    void testTrialBalanceProvesEqualDebitsAndCredits() {
        // Given balanced postings:
        // Cash (101001): DR 100,000 minor units ($1000.00)
        // Savings (201001): CR 100,000, DR 5,000 => Net CR 95,000
        // Fee Income (401001): CR 5,000
        // Interest Expense (501001): DR 2,000
        // Accrued Interest Payable (202001): CR 2,000
        // Sum DR = 100,000 + 2,000 = 102,000
        // Sum CR = 95,000 + 5,000 + 2,000 = 102,000
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[] {"101001", DebitCredit.DEBIT, 100000L});
        rows.add(new Object[] {"201001", DebitCredit.CREDIT, 100000L});
        rows.add(new Object[] {"201001", DebitCredit.DEBIT, 5000L});
        rows.add(new Object[] {"401001", DebitCredit.CREDIT, 5000L});
        rows.add(new Object[] {"501001", DebitCredit.DEBIT, 2000L});
        rows.add(new Object[] {"202001", DebitCredit.CREDIT, 2000L});

        when(postingLegRepository.sumAmountByGlAccountAndDirectionAsOfDate(asOfDate))
                .thenReturn(rows);

        TrialBalanceReport report = reportService.generateTrialBalance(asOfDate);

        assertThat(report).isNotNull();
        assertThat(report.isBalanced()).isTrue();
        assertThat(report.totalDebit()).isEqualTo(102000L);
        assertThat(report.totalCredit()).isEqualTo(102000L);
        assertThat(report.lineItems()).isNotEmpty();
    }

    @Test
    @DisplayName(
            "Balance Sheet proves fundamental accounting equation: Assets == Liabilities + Equity + RetainedEarnings")
    void testBalanceSheetProvesFundamentalEquation() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[] {"101001", DebitCredit.DEBIT, 100000L});
        rows.add(new Object[] {"201001", DebitCredit.CREDIT, 95000L});
        rows.add(new Object[] {"202001", DebitCredit.CREDIT, 2000L});
        rows.add(new Object[] {"401001", DebitCredit.CREDIT, 5000L});
        rows.add(new Object[] {"501001", DebitCredit.DEBIT, 2000L});

        when(postingLegRepository.sumAmountByGlAccountAndDirectionAsOfDate(asOfDate))
                .thenReturn(rows);

        BalanceSheetReport report = reportService.generateBalanceSheet(asOfDate);

        assertThat(report).isNotNull();
        assertThat(report.totalAssets()).isEqualTo(100000L);
        assertThat(report.totalLiabilities()).isEqualTo(97000L);
        assertThat(report.totalEquity()).isEqualTo(0L);
        assertThat(report.retainedEarnings()).isEqualTo(3000L); // 5000 revenue - 2000 expense
        assertThat(report.isBalanced()).isTrue();
        assertThat(report.totalAssets())
                .isEqualTo(report.totalLiabilities() + report.totalEquity() + report.retainedEarnings());
    }

    @Test
    @DisplayName("Profit and Loss computes correct Net Income = Total Revenue - Total Expense")
    void testProfitAndLossComputesNetOperatingIncome() {
        LocalDate fromDate = LocalDate.of(2026, 10, 1);
        LocalDate toDate = LocalDate.of(2026, 10, 24);

        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[] {"401001", DebitCredit.CREDIT, 15000L}); // $150.00 fee income
        rows.add(new Object[] {"501001", DebitCredit.DEBIT, 4500L}); // $45.00 interest expense

        when(postingLegRepository.sumAmountByGlAccountAndDirectionBetweenDates(fromDate, toDate))
                .thenReturn(rows);

        ProfitAndLossReport report = reportService.generateProfitAndLoss(fromDate, toDate);

        assertThat(report).isNotNull();
        assertThat(report.totalRevenue()).isEqualTo(15000L);
        assertThat(report.totalExpense()).isEqualTo(4500L);
        assertThat(report.netIncome()).isEqualTo(10500L);
        assertThat(report.revenues()).hasSize(1);
        assertThat(report.expenses()).hasSize(1);
    }
}

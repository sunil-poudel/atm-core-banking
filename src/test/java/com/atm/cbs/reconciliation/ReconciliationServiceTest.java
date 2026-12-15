package com.atm.cbs.reconciliation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.GlCategory;
import com.atm.cbs.ledger.domain.NormalBalance;
import com.atm.cbs.ledger.repository.GlAccountRepository;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.repository.PostingLegRepository;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.ProductType;
import com.atm.cbs.reconciliation.domain.ReconDiscrepancy;
import com.atm.cbs.reconciliation.domain.ReconStatus;
import com.atm.cbs.reconciliation.domain.ReconType;
import com.atm.cbs.reconciliation.domain.ReconciliationRun;
import com.atm.cbs.reconciliation.repository.ReconDiscrepancyRepository;
import com.atm.cbs.reconciliation.repository.ReconciliationRunRepository;
import com.atm.cbs.reconciliation.service.ReconciliationService;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock
    private GlAccountRepository glAccountRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TillRepository tillRepository;

    @Mock
    private PostingLegRepository postingLegRepository;

    @Mock
    private ReconciliationRunRepository runRepository;

    @Mock
    private ReconDiscrepancyRepository discrepancyRepository;

    @InjectMocks
    private ReconciliationService reconciliationService;

    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);
    private GlAccount savingsControlGl;
    private Product savingsProduct;
    private Account account1;
    private Account account2;

    @BeforeEach
    void setUp() {
        savingsControlGl = new GlAccount(
                "201001",
                "Savings Deposit Control Account",
                GlCategory.LIABILITY,
                NormalBalance.CREDIT,
                "201000",
                true);

        savingsProduct = new Product();
        savingsProduct.setProductCode("SAV-01");
        savingsProduct.setProductName("Regular Savings");
        savingsProduct.setProductType(ProductType.SAVINGS);
        savingsProduct.setGlControlAccountNumber("201001");

        Customer cust = new Customer();
        Branch branch = new Branch();

        account1 = new Account();
        account1.setId(101L);
        account1.setAccountNumber("ACC-1001");
        account1.setProduct(savingsProduct);
        account1.setCustomer(cust);
        account1.setBranch(branch);
        account1.setLedgerBalance(300000L); // $3,000.00

        account2 = new Account();
        account2.setId(102L);
        account2.setAccountNumber("ACC-1002");
        account2.setProduct(savingsProduct);
        account2.setCustomer(cust);
        account2.setBranch(branch);
        account2.setLedgerBalance(242050L); // $2,420.50

        lenient().when(runRepository.save(any(ReconciliationRun.class))).thenAnswer(i -> {
            ReconciliationRun r = i.getArgument(0);
            r.setId(1L);
            return r;
        });
    }

    @Test
    @DisplayName("Subledger-to-GL reconciliation passes with BALANCED status when subledger matches GL")
    void testReconcileSubledgerToGlBalancedState() {
        when(glAccountRepository.findByControlAccountTrue()).thenReturn(List.of(savingsControlGl));
        when(accountRepository.findByProductGlControlAccountNumber("201001")).thenReturn(List.of(account1, account2));

        // Subledger sum = 300,000 + 242,050 = 542,050
        List<Object[]> glRows = new ArrayList<>();
        glRows.add(new Object[] {DebitCredit.CREDIT, 542050L});
        when(postingLegRepository.sumAmountByGlAccountAsOfDate("201001", businessDate))
                .thenReturn(glRows);

        ReconciliationRun run = reconciliationService.reconcileSubledgerToGl(businessDate);

        assertThat(run).isNotNull();
        assertThat(run.getStatus()).isEqualTo(ReconStatus.BALANCED);
        assertThat(run.getSubledgerTotal()).isEqualTo(542050L);
        assertThat(run.getGlBalanceTotal()).isEqualTo(542050L);
        assertThat(run.getDiscrepancyAmount()).isEqualTo(0L);
        verify(discrepancyRepository, never()).save(any(ReconDiscrepancy.class));
    }

    @Test
    @DisplayName("Subledger-to-GL reconciliation detects injected variance and records discrepancy")
    void testReconcileSubledgerToGlDetectsDiscrepancy() {
        when(glAccountRepository.findByControlAccountTrue()).thenReturn(List.of(savingsControlGl));

        // Simulate unauthorized SQL tampering: account1 is inflated by $100.00 (10,000 minor units)
        account1.setLedgerBalance(310000L);
        when(accountRepository.findByProductGlControlAccountNumber("201001")).thenReturn(List.of(account1, account2));

        // GL control total remains at original legitimate $5,420.50 (542,050 minor units)
        List<Object[]> glRows = new ArrayList<>();
        glRows.add(new Object[] {DebitCredit.CREDIT, 542050L});
        when(postingLegRepository.sumAmountByGlAccountAsOfDate("201001", businessDate))
                .thenReturn(glRows);

        // Account 1 legitimate posted balance is 300,000
        List<Object[]> acc1Rows = new ArrayList<>();
        acc1Rows.add(new Object[] {DebitCredit.CREDIT, 300000L});
        when(postingLegRepository.sumAmountByAccountIdAndDirection(101L)).thenReturn(acc1Rows);

        // Account 2 legitimate posted balance is 242,050
        List<Object[]> acc2Rows = new ArrayList<>();
        acc2Rows.add(new Object[] {DebitCredit.CREDIT, 242050L});
        when(postingLegRepository.sumAmountByAccountIdAndDirection(102L)).thenReturn(acc2Rows);

        ReconciliationRun run = reconciliationService.reconcileSubledgerToGl(businessDate);

        assertThat(run).isNotNull();
        assertThat(run.getStatus()).isEqualTo(ReconStatus.VARIANCE_DETECTED);
        assertThat(run.getSubledgerTotal()).isEqualTo(552050L);
        assertThat(run.getGlBalanceTotal()).isEqualTo(542050L);
        assertThat(run.getDiscrepancyAmount()).isEqualTo(10000L);

        verify(discrepancyRepository, times(1))
                .save(argThat(disc -> disc.getAccountNumber().equals("ACC-1001")
                        && disc.getGlCode().equals("201001")
                        && disc.getVarianceAmount().equals(10000L)
                        && !disc.isResolved()));
    }

    @Test
    @DisplayName("Resolve discrepancy updates status to resolved and appends resolution notes")
    void testResolveDiscrepancy() {
        ReconciliationRun run = new ReconciliationRun(
                "REC-001",
                ReconType.SUBLEDGER_TO_GL,
                businessDate,
                552050L,
                542050L,
                10000L,
                ReconStatus.VARIANCE_DETECTED);
        run.setId(10L);

        ReconDiscrepancy discrepancy = new ReconDiscrepancy(run, "ACC-1001", "201001", 10000L, "Balance mismatch");
        discrepancy.setId(201L);

        when(discrepancyRepository.findById(201L)).thenReturn(Optional.of(discrepancy));
        when(discrepancyRepository.save(any(ReconDiscrepancy.class))).thenAnswer(i -> i.getArgument(0));

        ReconDiscrepancy resolved = reconciliationService.resolveDiscrepancy(201L, "Compensating journal posted");

        assertThat(resolved).isNotNull();
        assertThat(resolved.isResolved()).isTrue();
        assertThat(resolved.getNotes()).contains("Compensating journal posted");
    }

    @Test
    @DisplayName("Cash Till to GL reconciliation verifies till balances match Cash in Hand GL")
    void testReconcileCashTillToGl() {
        GlAccount cashGl =
                new GlAccount("101002", "Cash in Hand Tills", GlCategory.ASSET, NormalBalance.DEBIT, "100000", false);
        when(glAccountRepository.findByGlCode("101002")).thenReturn(Optional.of(cashGl));

        Till till1 = new Till(1L, "TILL-01", "USD");
        till1.setId(1L);
        till1.openTill(10L, 50000L); // $500.00

        Till till2 = new Till(1L, "TILL-02", "USD");
        till2.setId(2L);
        till2.openTill(11L, 70000L); // $700.00

        when(tillRepository.findAll()).thenReturn(List.of(till1, till2));

        List<Object[]> glRows = new ArrayList<>();
        glRows.add(new Object[] {DebitCredit.DEBIT, 120000L});
        when(postingLegRepository.sumAmountByGlAccountAsOfDate("101002", businessDate))
                .thenReturn(glRows);

        ReconciliationRun run = reconciliationService.reconcileCashTillToGl(businessDate);

        assertThat(run).isNotNull();
        assertThat(run.getStatus()).isEqualTo(ReconStatus.BALANCED);
        assertThat(run.getSubledgerTotal()).isEqualTo(120000L);
        assertThat(run.getGlBalanceTotal()).isEqualTo(120000L);
        assertThat(run.getDiscrepancyAmount()).isEqualTo(0L);
    }
}

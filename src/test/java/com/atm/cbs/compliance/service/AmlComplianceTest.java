package com.atm.cbs.compliance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.compliance.domain.*;
import com.atm.cbs.compliance.repository.AmlAlertRepository;
import com.atm.cbs.compliance.repository.AmlCaseRepository;
import com.atm.cbs.compliance.repository.CtrRecordRepository;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.KycStatus;
import com.atm.cbs.customer.repository.CustomerRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AmlComplianceTest {

    @Mock
    private CtrRecordRepository ctrRepository;

    @Mock
    private AmlAlertRepository alertRepository;

    @Mock
    private AmlCaseRepository caseRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private StructuringAnalyzer structuringAnalyzer;

    @Spy
    private SanctionsScreeningService sanctionsScreeningService;

    @InjectMocks
    private AmlDetectionService amlDetectionService;

    private Customer customer;
    private Account account;
    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);

    @BeforeEach
    void setUp() {
        structuringAnalyzer.clearHistory();

        customer = new Customer();
        customer.setId(10L);
        customer.setCifNumber("CIF-AML-01");
        customer.setFirstName("Viktor");
        customer.setLastName("Bout");
        customer.setKycStatus(KycStatus.VERIFIED);

        account = new Account();
        account.setId(100L);
        account.setAccountNumber("001-SAV-888888-8");
    }

    @Test
    @DisplayName("Example 30: Cash deposit of $12,500.00 (>= $10k) automatically generates CTR record and CTR alert")
    void testCtrTriggeredForCashDepositAboveThreshold() {
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(accountRepository.findById(100L)).thenReturn(Optional.of(account));
        when(ctrRepository.save(any(CtrRecord.class))).thenAnswer(i -> {
            CtrRecord r = i.getArgument(0);
            r.setId(1L);
            return r;
        });

        AmlDetectionService.CashEvaluationResult result = amlDetectionService.evaluateCashTransaction(
                10L, 100L, 1_250_000L, CtrTransactionType.DEPOSIT, "DEP-TX-001", businessDate, Instant.now());

        assertThat(result.ctrTriggered()).isTrue();
        assertThat(result.ctrRecord()).isNotNull();
        assertThat(result.ctrRecord().getCashAmount()).isEqualTo(1_250_000L);
        assertThat(result.ctrRecord().getFiledStatus()).isEqualTo(CtrFiledStatus.GENERATED);

        verify(ctrRepository).save(any(CtrRecord.class));
        verify(alertRepository).save(any(AmlAlert.class));
    }

    @Test
    @DisplayName("Cash deposit of $5,000.00 (< $10k) does not trigger CTR")
    void testNoCtrForSubThresholdDeposit() {
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(accountRepository.findById(100L)).thenReturn(Optional.of(account));

        AmlDetectionService.CashEvaluationResult result = amlDetectionService.evaluateCashTransaction(
                10L, 100L, 500_000L, CtrTransactionType.DEPOSIT, "DEP-TX-002", businessDate, Instant.now());

        assertThat(result.ctrTriggered()).isFalse();
        assertThat(result.ctrRecord()).isNull();
        verifyNoInteractions(ctrRepository);
    }

    @Test
    @DisplayName("Example 31: 2 deposits between $8,000 and $9,999 within 72h triggers STRUCTURING_PATTERN alert")
    void testStructuringPatternDetection() {
        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(accountRepository.findById(100L)).thenReturn(Optional.of(account));
        when(alertRepository.save(any(AmlAlert.class))).thenAnswer(i -> {
            AmlAlert a = i.getArgument(0);
            a.setId(1L);
            return a;
        });

        Instant day1 = Instant.parse("2026-10-24T10:00:00Z");
        Instant day2 = day1.plus(Duration.ofHours(28)); // Within 72 hours

        // Day 1: Deposit $9,500.00 (950,000 minor units) -> First deposit, no alert yet
        AmlDetectionService.CashEvaluationResult res1 = amlDetectionService.evaluateCashTransaction(
                10L, 100L, 950_000L, CtrTransactionType.DEPOSIT, "DEP-STR-1", businessDate, day1);

        assertThat(res1.structuringTriggered()).isFalse();

        // Day 2: Deposit $9,000.00 (900,000 minor units) -> Second deposit within 72h, structuring triggered!
        AmlDetectionService.CashEvaluationResult res2 = amlDetectionService.evaluateCashTransaction(
                10L, 100L, 900_000L, CtrTransactionType.DEPOSIT, "DEP-STR-2", businessDate, day2);

        assertThat(res2.structuringTriggered()).isTrue();
        assertThat(res2.structuringAlert()).isNotNull();
        assertThat(res2.structuringAlert().getAlertType()).isEqualTo(AlertType.STRUCTURING_PATTERN);
        assertThat(res2.structuringAlert().getSeverity()).isEqualTo(AlertSeverity.HIGH);

        verify(caseRepository).save(any(AmlCase.class));
    }

    @Test
    @DisplayName("Sanctions match flags customer KYC status to PENDING and creates compliance alert and case")
    void testSanctionsScreenAndFlagCustomer() {
        Customer sanctionedCustomer = new Customer();
        sanctionedCustomer.setId(20L);
        sanctionedCustomer.setFirstName("Viktor");
        sanctionedCustomer.setLastName("Bout");
        sanctionedCustomer.setKycStatus(KycStatus.VERIFIED);

        when(alertRepository.save(any(AmlAlert.class))).thenAnswer(i -> {
            AmlAlert a = i.getArgument(0);
            a.setId(10L);
            return a;
        });

        SanctionsScreeningService.ScreeningResult result =
                amlDetectionService.screenAndFlagCustomer(sanctionedCustomer, businessDate);

        assertThat(result.matched()).isTrue();
        assertThat(sanctionedCustomer.getKycStatus()).isEqualTo(KycStatus.PENDING);
        verify(customerRepository).save(sanctionedCustomer);

        ArgumentCaptor<AmlAlert> alertCaptor = ArgumentCaptor.forClass(AmlAlert.class);
        verify(alertRepository).save(alertCaptor.capture());
        assertThat(alertCaptor.getValue().getAlertType()).isEqualTo(AlertType.SANCTIONS_MATCH);
        assertThat(alertCaptor.getValue().getSeverity()).isEqualTo(AlertSeverity.CRITICAL);

        verify(caseRepository).save(any(AmlCase.class));
    }
}

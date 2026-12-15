package com.atm.cbs.compliance.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.compliance.domain.*;
import com.atm.cbs.compliance.repository.AmlAlertRepository;
import com.atm.cbs.compliance.repository.AmlCaseRepository;
import com.atm.cbs.compliance.repository.CtrRecordRepository;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.KycStatus;
import com.atm.cbs.customer.repository.CustomerRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AmlDetectionService {

    public static final long CTR_THRESHOLD_MINOR_UNITS = 1_000_000L; // $10,000.00

    public record CashEvaluationResult(
            boolean ctrTriggered, boolean structuringTriggered, CtrRecord ctrRecord, AmlAlert structuringAlert) {}

    private final CtrRecordRepository ctrRepository;
    private final AmlAlertRepository alertRepository;
    private final AmlCaseRepository caseRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final StructuringAnalyzer structuringAnalyzer;
    private final SanctionsScreeningService sanctionsScreeningService;

    public AmlDetectionService(
            CtrRecordRepository ctrRepository,
            AmlAlertRepository alertRepository,
            AmlCaseRepository caseRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            StructuringAnalyzer structuringAnalyzer,
            SanctionsScreeningService sanctionsScreeningService) {
        this.ctrRepository = ctrRepository;
        this.alertRepository = alertRepository;
        this.caseRepository = caseRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.structuringAnalyzer = structuringAnalyzer;
        this.sanctionsScreeningService = sanctionsScreeningService;
    }

    @Transactional
    public CashEvaluationResult evaluateCashTransaction(
            Long customerId,
            Long accountId,
            Long amountMinorUnits,
            CtrTransactionType type,
            String txRef,
            LocalDate businessDate,
            Instant timestamp) {
        Customer customer = customerRepository.findById(customerId).orElse(null);
        Account account =
                accountId != null ? accountRepository.findById(accountId).orElse(null) : null;

        boolean ctrTriggered = false;
        CtrRecord ctrRecord = null;

        // 1. CTR Rule: single cash transaction >= $10,000.00
        if (amountMinorUnits >= CTR_THRESHOLD_MINOR_UNITS && customer != null) {
            ctrTriggered = true;
            String ctrTxRef = (txRef != null && !txRef.isBlank())
                    ? txRef
                    : "CTR-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

            ctrRecord = new CtrRecord(ctrTxRef, customer, amountMinorUnits, type, businessDate);
            ctrRecord = ctrRepository.save(ctrRecord);

            String alertRef =
                    "ALT-CTR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            String jsonDetails = String.format(
                    "{\"rule\":\"CTR_THRESHOLD\",\"amount\":%d,\"threshold\":%d,\"type\":\"%s\"}",
                    amountMinorUnits, CTR_THRESHOLD_MINOR_UNITS, type.name());

            AmlAlert ctrAlert = new AmlAlert(
                    alertRef,
                    customer,
                    account,
                    AlertType.CTR_THRESHOLD,
                    AlertSeverity.MEDIUM,
                    jsonDetails,
                    businessDate);
            alertRepository.save(ctrAlert);
        }

        // 2. Structuring / Smurfing Rule: 2 or more cash transactions between $8,000 and $9,999 in 72h
        boolean structuringTriggered = structuringAnalyzer.recordAndCheckStructuring(
                customerId, amountMinorUnits, timestamp != null ? timestamp : Instant.now());
        AmlAlert structuringAlert = null;

        if (structuringTriggered && customer != null) {
            String alertRef =
                    "ALT-STR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            String jsonDetails = String.format(
                    "{\"rule\":\"STRUCTURING_PATTERN\",\"amount\":%d,\"timeWindowHours\":72}", amountMinorUnits);

            structuringAlert = new AmlAlert(
                    alertRef,
                    customer,
                    account,
                    AlertType.STRUCTURING_PATTERN,
                    AlertSeverity.HIGH,
                    jsonDetails,
                    businessDate);
            structuringAlert = alertRepository.save(structuringAlert);

            String caseRef =
                    "CASE-STR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            AmlCase amlCase = new AmlCase(caseRef, structuringAlert, null);
            amlCase.setInvestigationNotes(
                    "Automated structuring alert: multiple cash deposits below $10,000 within 72h");
            caseRepository.save(amlCase);
        }

        return new CashEvaluationResult(ctrTriggered, structuringTriggered, ctrRecord, structuringAlert);
    }

    @Transactional
    public SanctionsScreeningService.ScreeningResult screenAndFlagCustomer(Customer customer, LocalDate businessDate) {
        String fullName = customer.getFirstName() + " " + customer.getLastName();
        SanctionsScreeningService.ScreeningResult result = sanctionsScreeningService.screenCustomer(fullName);

        if (result.matched()) {
            customer.setKycStatus(KycStatus.PENDING);
            customerRepository.save(customer);

            String alertRef =
                    "ALT-SANC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            String jsonDetails = String.format(
                    "{\"rule\":\"SANCTIONS_MATCH\",\"similarityScore\":%.3f,\"matchedEntity\":\"%s\",\"listSource\":\"%s\"}",
                    result.similarityScore(), result.matchedEntity(), result.listSource());

            AmlAlert alert = new AmlAlert(
                    alertRef,
                    customer,
                    null,
                    AlertType.SANCTIONS_MATCH,
                    AlertSeverity.CRITICAL,
                    jsonDetails,
                    businessDate);
            alert = alertRepository.save(alert);

            String caseRef =
                    "CASE-SANC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            AmlCase amlCase = new AmlCase(caseRef, alert, null);
            amlCase.setInvestigationNotes("Automated sanctions screening hit: " + result.matchedEntity() + " ("
                    + result.similarityScore() + ")");
            caseRepository.save(amlCase);
        }

        return result;
    }
}

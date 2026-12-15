package com.atm.cbs.reconciliation.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "reconciliation_run")
public class ReconciliationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_reference", nullable = false, unique = true, length = 64)
    private String runReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "recon_type", nullable = false, length = 32)
    private ReconType reconType;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Column(name = "subledger_total", nullable = false)
    private Long subledgerTotal;

    @Column(name = "gl_balance_total", nullable = false)
    private Long glBalanceTotal;

    @Column(name = "discrepancy_amount", nullable = false)
    private Long discrepancyAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private ReconStatus status;

    @Column(name = "reconciled_at", nullable = false)
    private Instant reconciledAt = Instant.now();

    protected ReconciliationRun() {}

    public ReconciliationRun(
            String runReference,
            ReconType reconType,
            LocalDate businessDate,
            Long subledgerTotal,
            Long glBalanceTotal,
            Long discrepancyAmount,
            ReconStatus status) {
        this.runReference = runReference;
        this.reconType = reconType;
        this.businessDate = businessDate;
        this.subledgerTotal = subledgerTotal;
        this.glBalanceTotal = glBalanceTotal;
        this.discrepancyAmount = discrepancyAmount;
        this.status = status;
        this.reconciledAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRunReference() {
        return runReference;
    }

    public void setRunReference(String runReference) {
        this.runReference = runReference;
    }

    public ReconType getReconType() {
        return reconType;
    }

    public void setReconType(ReconType reconType) {
        this.reconType = reconType;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public Long getSubledgerTotal() {
        return subledgerTotal;
    }

    public void setSubledgerTotal(Long subledgerTotal) {
        this.subledgerTotal = subledgerTotal;
    }

    public Long getGlBalanceTotal() {
        return glBalanceTotal;
    }

    public void setGlBalanceTotal(Long glBalanceTotal) {
        this.glBalanceTotal = glBalanceTotal;
    }

    public Long getDiscrepancyAmount() {
        return discrepancyAmount;
    }

    public void setDiscrepancyAmount(Long discrepancyAmount) {
        this.discrepancyAmount = discrepancyAmount;
    }

    public ReconStatus getStatus() {
        return status;
    }

    public void setStatus(ReconStatus status) {
        this.status = status;
    }

    public Instant getReconciledAt() {
        return reconciledAt;
    }

    public void setReconciledAt(Instant reconciledAt) {
        this.reconciledAt = reconciledAt;
    }
}

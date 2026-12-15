package com.atm.cbs.reconciliation.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "recon_discrepancy")
public class ReconDiscrepancy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reconciliation_run_id", nullable = false)
    private ReconciliationRun reconciliationRun;

    @Column(name = "account_number", nullable = false, length = 32)
    private String accountNumber;

    @Column(name = "gl_code", nullable = false, length = 16)
    private String glCode;

    @Column(name = "variance_amount", nullable = false)
    private Long varianceAmount;

    @Column(name = "notes", length = 255)
    private String notes;

    @Column(name = "resolved", nullable = false)
    private boolean resolved = false;

    protected ReconDiscrepancy() {}

    public ReconDiscrepancy(
            ReconciliationRun reconciliationRun,
            String accountNumber,
            String glCode,
            Long varianceAmount,
            String notes) {
        this.reconciliationRun = reconciliationRun;
        this.accountNumber = accountNumber;
        this.glCode = glCode;
        this.varianceAmount = varianceAmount;
        this.notes = notes;
        this.resolved = false;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ReconciliationRun getReconciliationRun() {
        return reconciliationRun;
    }

    public void setReconciliationRun(ReconciliationRun reconciliationRun) {
        this.reconciliationRun = reconciliationRun;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getGlCode() {
        return glCode;
    }

    public void setGlCode(String glCode) {
        this.glCode = glCode;
    }

    public Long getVarianceAmount() {
        return varianceAmount;
    }

    public void setVarianceAmount(Long varianceAmount) {
        this.varianceAmount = varianceAmount;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }
}

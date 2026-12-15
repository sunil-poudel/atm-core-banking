package com.atm.cbs.batch.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "eod_batch_run")
public class EodBatchRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_run_reference", nullable = false, unique = true, length = 64)
    private String batchRunReference;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private EodBatchStatus status = EodBatchStatus.RUNNING;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "triggered_by", nullable = false, length = 64)
    private String triggeredBy;

    protected EodBatchRun() {}

    public EodBatchRun(String batchRunReference, LocalDate businessDate, String triggeredBy) {
        this.batchRunReference = batchRunReference;
        this.businessDate = businessDate;
        this.triggeredBy = triggeredBy;
        this.status = EodBatchStatus.RUNNING;
        this.startedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBatchRunReference() {
        return batchRunReference;
    }

    public void setBatchRunReference(String batchRunReference) {
        this.batchRunReference = batchRunReference;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public EodBatchStatus getStatus() {
        return status;
    }

    public void setStatus(EodBatchStatus status) {
        this.status = status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public String getTriggeredBy() {
        return triggeredBy;
    }

    public void setTriggeredBy(String triggeredBy) {
        this.triggeredBy = triggeredBy;
    }
}

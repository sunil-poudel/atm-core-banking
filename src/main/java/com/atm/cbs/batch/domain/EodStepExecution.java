package com.atm.cbs.batch.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "eod_step_execution",
        uniqueConstraints = @UniqueConstraint(columnNames = {"batch_run_id", "step_sequence"}))
public class EodStepExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_run_id", nullable = false)
    private EodBatchRun batchRun;

    @Column(name = "step_sequence", nullable = false)
    private int stepSequence;

    @Column(name = "step_name", nullable = false, length = 64)
    private String stepName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private EodStepStatus status = EodStepStatus.PENDING;

    @Column(name = "records_processed", nullable = false)
    private int recordsProcessed = 0;

    @Column(name = "records_failed", nullable = false)
    private int recordsFailed = 0;

    @Column(name = "error_details", columnDefinition = "TEXT")
    private String errorDetails;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected EodStepExecution() {}

    public EodStepExecution(EodBatchRun batchRun, int stepSequence, String stepName) {
        this.batchRun = batchRun;
        this.stepSequence = stepSequence;
        this.stepName = stepName;
        this.status = EodStepStatus.PENDING;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public EodBatchRun getBatchRun() {
        return batchRun;
    }

    public void setBatchRun(EodBatchRun batchRun) {
        this.batchRun = batchRun;
    }

    public int getStepSequence() {
        return stepSequence;
    }

    public void setStepSequence(int stepSequence) {
        this.stepSequence = stepSequence;
    }

    public String getStepName() {
        return stepName;
    }

    public void setStepName(String stepName) {
        this.stepName = stepName;
    }

    public EodStepStatus getStatus() {
        return status;
    }

    public void setStatus(EodStepStatus status) {
        this.status = status;
    }

    public int getRecordsProcessed() {
        return recordsProcessed;
    }

    public void setRecordsProcessed(int recordsProcessed) {
        this.recordsProcessed = recordsProcessed;
    }

    public int getRecordsFailed() {
        return recordsFailed;
    }

    public void setRecordsFailed(int recordsFailed) {
        this.recordsFailed = recordsFailed;
    }

    public String getErrorDetails() {
        return errorDetails;
    }

    public void setErrorDetails(String errorDetails) {
        this.errorDetails = errorDetails;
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
}

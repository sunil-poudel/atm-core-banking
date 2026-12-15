package com.atm.cbs.si.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "si_execution_log")
public class SiExecutionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instruction_id", nullable = false)
    private StandingInstruction instruction;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "execution_status", nullable = false, length = 32)
    private SiExecutionStatus executionStatus;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "journal_entry_id")
    private Long journalEntryId;

    @Column(name = "executed_at", nullable = false, updatable = false)
    private Instant executedAt = Instant.now();

    public SiExecutionLog() {}

    public SiExecutionLog(
            StandingInstruction instruction,
            LocalDate businessDate,
            SiExecutionStatus executionStatus,
            String failureReason,
            Long journalEntryId) {
        this.instruction = instruction;
        this.businessDate = businessDate;
        this.executionStatus = executionStatus;
        this.failureReason = failureReason;
        this.journalEntryId = journalEntryId;
        this.executedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public StandingInstruction getInstruction() {
        return instruction;
    }

    public void setInstruction(StandingInstruction instruction) {
        this.instruction = instruction;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public SiExecutionStatus getExecutionStatus() {
        return executionStatus;
    }

    public void setExecutionStatus(SiExecutionStatus executionStatus) {
        this.executionStatus = executionStatus;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public Long getJournalEntryId() {
        return journalEntryId;
    }

    public void setJournalEntryId(Long journalEntryId) {
        this.journalEntryId = journalEntryId;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(Instant executedAt) {
        this.executedAt = executedAt;
    }
}

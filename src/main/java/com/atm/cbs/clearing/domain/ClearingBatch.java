package com.atm.cbs.clearing.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "clearing_batch")
public class ClearingBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_number", nullable = false, unique = true, length = 64)
    private String batchNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "clearing_cycle", nullable = false, length = 32)
    private ClearingCycle clearingCycle;

    @Enumerated(EnumType.STRING)
    @Column(name = "clearing_direction", nullable = false, length = 16)
    private ClearingDirection clearingDirection;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Column(name = "total_count", nullable = false)
    private int totalCount = 0;

    @Column(name = "total_amount", nullable = false)
    private Long totalAmount = 0L;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ClearingBatchStatus status = ClearingBatchStatus.OPEN;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "settled_at")
    private Instant settledAt;

    protected ClearingBatch() {}

    public ClearingBatch(
            String batchNumber,
            ClearingCycle clearingCycle,
            ClearingDirection clearingDirection,
            LocalDate businessDate) {
        this.batchNumber = batchNumber;
        this.clearingCycle = clearingCycle;
        this.clearingDirection = clearingDirection;
        this.businessDate = businessDate;
        this.status = ClearingBatchStatus.OPEN;
        this.totalCount = 0;
        this.totalAmount = 0L;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public ClearingCycle getClearingCycle() {
        return clearingCycle;
    }

    public void setClearingCycle(ClearingCycle clearingCycle) {
        this.clearingCycle = clearingCycle;
    }

    public ClearingDirection getClearingDirection() {
        return clearingDirection;
    }

    public void setClearingDirection(ClearingDirection clearingDirection) {
        this.clearingDirection = clearingDirection;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public Long getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(Long totalAmount) {
        this.totalAmount = totalAmount;
    }

    public ClearingBatchStatus getStatus() {
        return status;
    }

    public void setStatus(ClearingBatchStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getSettledAt() {
        return settledAt;
    }

    public void setSettledAt(Instant settledAt) {
        this.settledAt = settledAt;
    }
}

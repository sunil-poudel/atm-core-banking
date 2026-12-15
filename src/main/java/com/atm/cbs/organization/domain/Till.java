package com.atm.cbs.organization.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "till")
public class Till {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "till_code", nullable = false, unique = true, length = 32)
    private String tillCode;

    @Column(name = "gl_account_number", nullable = false, length = 16)
    private String glAccountNumber = "101002";

    @Column(name = "current_balance", nullable = false)
    private long currentBalance = 0;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "assigned_user_id")
    private Long assignedUserId;

    @Column(name = "is_open", nullable = false)
    private boolean open = false;

    @Column(name = "opened_at")
    private Instant openedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Till() {}

    public Till(Long branchId, String tillCode, String currency) {
        this.branchId = branchId;
        this.tillCode = tillCode;
        this.currency = currency;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getTillCode() {
        return tillCode;
    }

    public String getGlAccountNumber() {
        return glAccountNumber;
    }

    public long getCurrentBalance() {
        return currentBalance;
    }

    public String getCurrency() {
        return currency;
    }

    public Long getAssignedUserId() {
        return assignedUserId;
    }

    public boolean isOpen() {
        return open;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void openTill(Long userId, long startingBalance) {
        if (this.open) {
            throw new IllegalStateException("Till is already open");
        }
        this.assignedUserId = userId;
        this.currentBalance = startingBalance;
        this.open = true;
        this.openedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public void closeTill() {
        if (!this.open) {
            throw new IllegalStateException("Till is not open");
        }
        this.open = false;
        this.closedAt = Instant.now();
        this.assignedUserId = null;
        this.updatedAt = Instant.now();
    }

    public void credit(long amountMinor) {
        this.currentBalance += amountMinor;
        this.updatedAt = Instant.now();
    }

    public void debit(long amountMinor) {
        if (this.currentBalance < amountMinor) {
            throw new IllegalStateException("Insufficient cash in till drawer");
        }
        this.currentBalance -= amountMinor;
        this.updatedAt = Instant.now();
    }
}

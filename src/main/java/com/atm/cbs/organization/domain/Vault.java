package com.atm.cbs.organization.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "vault")
public class Vault {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "vault_name", nullable = false, length = 64)
    private String vaultName;

    @Column(name = "gl_account_number", nullable = false, length = 16)
    private String glAccountNumber = "101001";

    @Column(name = "current_balance", nullable = false)
    private long currentBalance = 0;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Vault() {}

    public Vault(Long branchId, String vaultName, String currency) {
        this.branchId = branchId;
        this.vaultName = vaultName;
        this.currency = currency;
    }

    public Long getId() {
        return id;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getVaultName() {
        return vaultName;
    }

    public String getGlAccountNumber() {
        return glAccountNumber;
    }

    public long getCurrentBalance() {
        return currentBalance;
    }

    public void setCurrentBalance(long currentBalance) {
        this.currentBalance = currentBalance;
    }

    public long getCashBalance() {
        return currentBalance;
    }

    public void setCashBalance(long cashBalance) {
        this.currentBalance = cashBalance;
    }

    public String getCurrency() {
        return currency;
    }

    public boolean isActive() {
        return active;
    }

    public void credit(long amountMinor) {
        this.currentBalance += amountMinor;
        this.updatedAt = Instant.now();
    }

    public void debit(long amountMinor) {
        if (this.currentBalance < amountMinor) {
            throw new IllegalStateException("Insufficient vault cash balance");
        }
        this.currentBalance -= amountMinor;
        this.updatedAt = Instant.now();
    }
}

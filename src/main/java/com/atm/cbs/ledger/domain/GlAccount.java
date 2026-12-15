package com.atm.cbs.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "gl_account")
public class GlAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "gl_code", nullable = false, unique = true, length = 16)
    private String glCode;

    @Column(name = "account_name", nullable = false, length = 128)
    private String accountName;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 16)
    private GlCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "normal_balance", nullable = false, length = 8)
    private NormalBalance normalBalance;

    @Column(name = "parent_gl_code", length = 16)
    private String parentGlCode;

    @Column(name = "is_control_account", nullable = false)
    private boolean controlAccount = false;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public GlAccount() {}

    public GlAccount(
            String glCode,
            String accountName,
            GlCategory category,
            NormalBalance normalBalance,
            String parentGlCode,
            boolean controlAccount) {
        this.glCode = glCode;
        this.accountName = accountName;
        this.category = category;
        this.normalBalance = normalBalance;
        this.parentGlCode = parentGlCode;
        this.controlAccount = controlAccount;
    }

    public Long getId() {
        return id;
    }

    public String getGlCode() {
        return glCode;
    }

    public String getAccountName() {
        return accountName;
    }

    public GlCategory getCategory() {
        return category;
    }

    public NormalBalance getNormalBalance() {
        return normalBalance;
    }

    public String getParentGlCode() {
        return parentGlCode;
    }

    public boolean isControlAccount() {
        return controlAccount;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

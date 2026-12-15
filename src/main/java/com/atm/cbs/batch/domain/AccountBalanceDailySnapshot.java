package com.atm.cbs.batch.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "account_balance_daily_snapshot",
        uniqueConstraints = @UniqueConstraint(columnNames = {"business_date", "account_id"}))
public class AccountBalanceDailySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "ledger_balance", nullable = false)
    private Long ledgerBalance;

    @Column(name = "available_balance", nullable = false)
    private Long availableBalance;

    @Column(name = "accrued_interest_payable", nullable = false)
    private Long accruedInterestPayable;

    @Column(name = "accrued_interest_receivable", nullable = false)
    private Long accruedInterestReceivable;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AccountBalanceDailySnapshot() {}

    public AccountBalanceDailySnapshot(
            LocalDate businessDate,
            Account account,
            Long ledgerBalance,
            Long availableBalance,
            Long accruedInterestPayable,
            Long accruedInterestReceivable) {
        this.businessDate = businessDate;
        this.account = account;
        this.ledgerBalance = ledgerBalance;
        this.availableBalance = availableBalance;
        this.accruedInterestPayable = accruedInterestPayable;
        this.accruedInterestReceivable = accruedInterestReceivable;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Long getLedgerBalance() {
        return ledgerBalance;
    }

    public void setLedgerBalance(Long ledgerBalance) {
        this.ledgerBalance = ledgerBalance;
    }

    public Long getAvailableBalance() {
        return availableBalance;
    }

    public void setAvailableBalance(Long availableBalance) {
        this.availableBalance = availableBalance;
    }

    public Long getAccruedInterestPayable() {
        return accruedInterestPayable;
    }

    public void setAccruedInterestPayable(Long accruedInterestPayable) {
        this.accruedInterestPayable = accruedInterestPayable;
    }

    public Long getAccruedInterestReceivable() {
        return accruedInterestReceivable;
    }

    public void setAccruedInterestReceivable(Long accruedInterestReceivable) {
        this.accruedInterestReceivable = accruedInterestReceivable;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

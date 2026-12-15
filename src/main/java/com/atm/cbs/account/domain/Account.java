package com.atm.cbs.account.domain;

import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.product.domain.Product;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "account")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false, unique = true, length = 32)
    private String accountNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 32)
    private AccountStatus accountStatus = AccountStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "operating_mode", nullable = false, length = 32)
    private OperatingMode operatingMode = OperatingMode.SINGLE;

    @Column(name = "ledger_balance", nullable = false)
    private Long ledgerBalance = 0L;

    @Column(name = "accrued_interest_receivable", nullable = false)
    private Long accruedInterestReceivable = 0L;

    @Column(name = "accrued_interest_payable", nullable = false)
    private Long accruedInterestPayable = 0L;

    @Column(name = "overdraft_limit", nullable = false)
    private Long overdraftLimit = 0L;

    @Column(name = "minimum_balance_override")
    private Long minimumBalanceOverride;

    @Column(name = "last_transaction_date")
    private LocalDate lastTransactionDate;

    @Column(name = "dormant_since")
    private LocalDate dormantSince;

    @Column(name = "opened_date")
    private LocalDate openedDate;

    @Column(name = "closed_date")
    private LocalDate closedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Account() {}

    public Account(
            String accountNumber,
            Customer customer,
            Product product,
            Branch branch,
            String currency,
            AccountStatus accountStatus,
            OperatingMode operatingMode,
            Long minimumBalanceOverride,
            Long overdraftLimit) {
        this.accountNumber = accountNumber;
        this.customer = customer;
        this.product = product;
        this.branch = branch;
        this.currency = currency != null ? currency : "USD";
        this.accountStatus = accountStatus != null ? accountStatus : AccountStatus.DRAFT;
        this.operatingMode = operatingMode != null ? operatingMode : OperatingMode.SINGLE;
        this.minimumBalanceOverride = minimumBalanceOverride;
        this.overdraftLimit = overdraftLimit != null ? overdraftLimit : 0L;
        this.ledgerBalance = 0L;
        this.accruedInterestReceivable = 0L;
        this.accruedInterestPayable = 0L;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public OperatingMode getOperatingMode() {
        return operatingMode;
    }

    public void setOperatingMode(OperatingMode operatingMode) {
        this.operatingMode = operatingMode;
    }

    public Long getLedgerBalance() {
        return ledgerBalance;
    }

    public void setLedgerBalance(Long ledgerBalance) {
        this.ledgerBalance = ledgerBalance;
    }

    public Long getAccruedInterestReceivable() {
        return accruedInterestReceivable;
    }

    public void setAccruedInterestReceivable(Long accruedInterestReceivable) {
        this.accruedInterestReceivable = accruedInterestReceivable;
    }

    public Long getAccruedInterestPayable() {
        return accruedInterestPayable;
    }

    public void setAccruedInterestPayable(Long accruedInterestPayable) {
        this.accruedInterestPayable = accruedInterestPayable;
    }

    public Long getOverdraftLimit() {
        return overdraftLimit;
    }

    public void setOverdraftLimit(Long overdraftLimit) {
        this.overdraftLimit = overdraftLimit;
    }

    public Long getMinimumBalanceOverride() {
        return minimumBalanceOverride;
    }

    public void setMinimumBalanceOverride(Long minimumBalanceOverride) {
        this.minimumBalanceOverride = minimumBalanceOverride;
    }

    public LocalDate getLastTransactionDate() {
        return lastTransactionDate;
    }

    public void setLastTransactionDate(LocalDate lastTransactionDate) {
        this.lastTransactionDate = lastTransactionDate;
    }

    public LocalDate getDormantSince() {
        return dormantSince;
    }

    public void setDormantSince(LocalDate dormantSince) {
        this.dormantSince = dormantSince;
    }

    public LocalDate getOpenedDate() {
        return openedDate;
    }

    public void setOpenedDate(LocalDate openedDate) {
        this.openedDate = openedDate;
    }

    public LocalDate getClosedDate() {
        return closedDate;
    }

    public void setClosedDate(LocalDate closedDate) {
        this.closedDate = closedDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

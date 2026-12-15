package com.atm.cbs.compliance.domain;

import com.atm.cbs.customer.domain.Customer;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "ctr_record")
public class CtrRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_reference", nullable = false, unique = true, length = 64)
    private String transactionReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "cash_amount", nullable = false)
    private Long cashAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 16)
    private CtrTransactionType transactionType;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "filed_status", nullable = false, length = 32)
    private CtrFiledStatus filedStatus = CtrFiledStatus.GENERATED;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected CtrRecord() {}

    public CtrRecord(
            String transactionReference,
            Customer customer,
            Long cashAmount,
            CtrTransactionType transactionType,
            LocalDate businessDate) {
        this.transactionReference = transactionReference;
        this.customer = customer;
        this.cashAmount = cashAmount;
        this.transactionType = transactionType;
        this.businessDate = businessDate;
        this.filedStatus = CtrFiledStatus.GENERATED;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Long getCashAmount() {
        return cashAmount;
    }

    public void setCashAmount(Long cashAmount) {
        this.cashAmount = cashAmount;
    }

    public CtrTransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(CtrTransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public CtrFiledStatus getFiledStatus() {
        return filedStatus;
    }

    public void setFiledStatus(CtrFiledStatus filedStatus) {
        this.filedStatus = filedStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

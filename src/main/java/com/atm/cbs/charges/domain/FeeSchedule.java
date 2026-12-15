package com.atm.cbs.charges.domain;

import com.atm.cbs.product.domain.Product;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "fee_schedule")
public class FeeSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fee_code", nullable = false, unique = true, length = 32)
    private String feeCode;

    @Column(name = "fee_name", nullable = false, length = 128)
    private String feeName;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_type", nullable = false, length = 32)
    private FeeType feeType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "fee_gl_income_account", nullable = false, length = 16)
    private String feeGlIncomeAccount;

    @Column(name = "charge_amount", nullable = false)
    private Long chargeAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequency", nullable = false, length = 16)
    private FeeFrequency frequency = FeeFrequency.ONE_TIME;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FeeSchedule() {}

    public FeeSchedule(
            String feeCode,
            String feeName,
            FeeType feeType,
            Product product,
            String feeGlIncomeAccount,
            Long chargeAmount,
            FeeFrequency frequency) {
        this.feeCode = feeCode;
        this.feeName = feeName;
        this.feeType = feeType;
        this.product = product;
        this.feeGlIncomeAccount = feeGlIncomeAccount;
        this.chargeAmount = chargeAmount;
        this.frequency = frequency != null ? frequency : FeeFrequency.ONE_TIME;
        this.isActive = true;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFeeCode() {
        return feeCode;
    }

    public void setFeeCode(String feeCode) {
        this.feeCode = feeCode;
    }

    public String getFeeName() {
        return feeName;
    }

    public void setFeeName(String feeName) {
        this.feeName = feeName;
    }

    public FeeType getFeeType() {
        return feeType;
    }

    public void setFeeType(FeeType feeType) {
        this.feeType = feeType;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getFeeGlIncomeAccount() {
        return feeGlIncomeAccount;
    }

    public void setFeeGlIncomeAccount(String feeGlIncomeAccount) {
        this.feeGlIncomeAccount = feeGlIncomeAccount;
    }

    public Long getChargeAmount() {
        return chargeAmount;
    }

    public void setChargeAmount(Long chargeAmount) {
        this.chargeAmount = chargeAmount;
    }

    public FeeFrequency getFrequency() {
        return frequency;
    }

    public void setFrequency(FeeFrequency frequency) {
        this.frequency = frequency;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

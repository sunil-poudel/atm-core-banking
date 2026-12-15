package com.atm.cbs.product.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_code", nullable = false, unique = true, length = 16)
    private String productCode;

    @Column(name = "product_name", nullable = false, length = 128)
    private String productName;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 32)
    private ProductType productType;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "gl_control_account_number", nullable = false, length = 16)
    private String glControlAccountNumber;

    @Column(name = "interest_expense_gl_number", length = 16)
    private String interestExpenseGlNumber;

    @Column(name = "interest_payable_gl_number", length = 16)
    private String interestPayableGlNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_count_convention", nullable = false, length = 16)
    private DayCountConvention dayCountConvention = DayCountConvention.ACTUAL_365;

    @Enumerated(EnumType.STRING)
    @Column(name = "compounding_frequency", nullable = false, length = 16)
    private CompoundingFrequency compoundingFrequency = CompoundingFrequency.MONTHLY;

    @Column(name = "minimum_balance", nullable = false)
    private Long minimumBalance = 0L;

    @Column(name = "dormancy_days", nullable = false)
    private int dormancyDays = 730;

    @Column(name = "is_overdraft_allowed", nullable = false)
    private boolean isOverdraftAllowed = false;

    @Column(name = "max_overdraft_limit", nullable = false)
    private Long maxOverdraftLimit = 0L;

    @Column(name = "tds_rate_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal tdsRatePercentage = new BigDecimal("10.00");

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Product() {}

    public Product(
            String productCode,
            String productName,
            ProductType productType,
            String currency,
            String glControlAccountNumber,
            String interestExpenseGlNumber,
            String interestPayableGlNumber,
            DayCountConvention dayCountConvention,
            CompoundingFrequency compoundingFrequency,
            Long minimumBalance,
            int dormancyDays,
            boolean isOverdraftAllowed,
            Long maxOverdraftLimit,
            BigDecimal tdsRatePercentage) {
        this.productCode = productCode;
        this.productName = productName;
        this.productType = productType;
        this.currency = currency != null ? currency : "USD";
        this.glControlAccountNumber = glControlAccountNumber;
        this.interestExpenseGlNumber = interestExpenseGlNumber;
        this.interestPayableGlNumber = interestPayableGlNumber;
        this.dayCountConvention = dayCountConvention != null ? dayCountConvention : DayCountConvention.ACTUAL_365;
        this.compoundingFrequency = compoundingFrequency != null ? compoundingFrequency : CompoundingFrequency.MONTHLY;
        this.minimumBalance = minimumBalance != null ? minimumBalance : 0L;
        this.dormancyDays = dormancyDays;
        this.isOverdraftAllowed = isOverdraftAllowed;
        this.maxOverdraftLimit = maxOverdraftLimit != null ? maxOverdraftLimit : 0L;
        this.tdsRatePercentage = tdsRatePercentage != null ? tdsRatePercentage : new BigDecimal("10.00");
        this.isActive = true;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public ProductType getProductType() {
        return productType;
    }

    public void setProductType(ProductType productType) {
        this.productType = productType;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getGlControlAccountNumber() {
        return glControlAccountNumber;
    }

    public void setGlControlAccountNumber(String glControlAccountNumber) {
        this.glControlAccountNumber = glControlAccountNumber;
    }

    public String getInterestExpenseGlNumber() {
        return interestExpenseGlNumber;
    }

    public void setInterestExpenseGlNumber(String interestExpenseGlNumber) {
        this.interestExpenseGlNumber = interestExpenseGlNumber;
    }

    public String getInterestPayableGlNumber() {
        return interestPayableGlNumber;
    }

    public void setInterestPayableGlNumber(String interestPayableGlNumber) {
        this.interestPayableGlNumber = interestPayableGlNumber;
    }

    public DayCountConvention getDayCountConvention() {
        return dayCountConvention;
    }

    public void setDayCountConvention(DayCountConvention dayCountConvention) {
        this.dayCountConvention = dayCountConvention;
    }

    public CompoundingFrequency getCompoundingFrequency() {
        return compoundingFrequency;
    }

    public void setCompoundingFrequency(CompoundingFrequency compoundingFrequency) {
        this.compoundingFrequency = compoundingFrequency;
    }

    public Long getMinimumBalance() {
        return minimumBalance;
    }

    public void setMinimumBalance(Long minimumBalance) {
        this.minimumBalance = minimumBalance;
    }

    public int getDormancyDays() {
        return dormancyDays;
    }

    public void setDormancyDays(int dormancyDays) {
        this.dormancyDays = dormancyDays;
    }

    public boolean isOverdraftAllowed() {
        return isOverdraftAllowed;
    }

    public void setOverdraftAllowed(boolean overdraftAllowed) {
        isOverdraftAllowed = overdraftAllowed;
    }

    public Long getMaxOverdraftLimit() {
        return maxOverdraftLimit;
    }

    public void setMaxOverdraftLimit(Long maxOverdraftLimit) {
        this.maxOverdraftLimit = maxOverdraftLimit;
    }

    public BigDecimal getTdsRatePercentage() {
        return tdsRatePercentage;
    }

    public void setTdsRatePercentage(BigDecimal tdsRatePercentage) {
        this.tdsRatePercentage = tdsRatePercentage;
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

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

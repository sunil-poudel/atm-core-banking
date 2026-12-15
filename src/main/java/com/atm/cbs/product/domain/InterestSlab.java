package com.atm.cbs.product.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "interest_slab")
public class InterestSlab {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rate_version_id", nullable = false)
    private RateVersion rateVersion;

    @Column(name = "tier_number", nullable = false)
    private int tierNumber;

    @Column(name = "from_balance", nullable = false)
    private Long fromBalance;

    @Column(name = "to_balance")
    private Long toBalance;

    @Column(name = "annual_rate_percentage", nullable = false, precision = 7, scale = 4)
    private BigDecimal annualRatePercentage;

    @Column(name = "is_progressive", nullable = false)
    private boolean isProgressive = true;

    public InterestSlab() {}

    public InterestSlab(
            RateVersion rateVersion,
            int tierNumber,
            Long fromBalance,
            Long toBalance,
            BigDecimal annualRatePercentage,
            boolean isProgressive) {
        this.rateVersion = rateVersion;
        this.tierNumber = tierNumber;
        this.fromBalance = fromBalance;
        this.toBalance = toBalance;
        this.annualRatePercentage = annualRatePercentage;
        this.isProgressive = isProgressive;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public RateVersion getRateVersion() {
        return rateVersion;
    }

    public void setRateVersion(RateVersion rateVersion) {
        this.rateVersion = rateVersion;
    }

    public int getTierNumber() {
        return tierNumber;
    }

    public void setTierNumber(int tierNumber) {
        this.tierNumber = tierNumber;
    }

    public Long getFromBalance() {
        return fromBalance;
    }

    public void setFromBalance(Long fromBalance) {
        this.fromBalance = fromBalance;
    }

    public Long getToBalance() {
        return toBalance;
    }

    public void setToBalance(Long toBalance) {
        this.toBalance = toBalance;
    }

    public BigDecimal getAnnualRatePercentage() {
        return annualRatePercentage;
    }

    public void setAnnualRatePercentage(BigDecimal annualRatePercentage) {
        this.annualRatePercentage = annualRatePercentage;
    }

    public boolean isProgressive() {
        return isProgressive;
    }

    public void setProgressive(boolean progressive) {
        isProgressive = progressive;
    }
}

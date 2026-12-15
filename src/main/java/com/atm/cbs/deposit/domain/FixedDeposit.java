package com.atm.cbs.deposit.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "fixed_deposit")
public class FixedDeposit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;

    @Column(name = "principal_amount", nullable = false)
    private Long principalAmount;

    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;

    @Column(name = "tenure_days", nullable = false)
    private int tenureDays = 0;

    @Column(name = "annual_interest_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal annualInterestRate;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Column(name = "maturity_date", nullable = false)
    private LocalDate maturityDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "maturity_instruction", nullable = false, length = 32)
    private MaturityInstruction maturityInstruction = MaturityInstruction.RENEW_PRINCIPAL_AND_INTEREST;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "maturity_payout_account_id")
    private Account maturityPayoutAccount;

    @Column(name = "accrued_interest_cumulative", nullable = false)
    private Long accruedInterestCumulative = 0L;

    @Column(name = "expected_maturity_amount", nullable = false)
    private Long expectedMaturityAmount;

    @Column(name = "premature_penalty_rate_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal prematurePenaltyRatePercentage = new BigDecimal("1.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "deposit_status", nullable = false, length = 32)
    private DepositStatus depositStatus = DepositStatus.ACTIVE;

    @Column(name = "closed_date")
    private LocalDate closedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public FixedDeposit() {}

    public FixedDeposit(
            Account account,
            Long principalAmount,
            int tenureMonths,
            int tenureDays,
            BigDecimal annualInterestRate,
            LocalDate bookingDate,
            LocalDate maturityDate,
            MaturityInstruction maturityInstruction,
            Account maturityPayoutAccount,
            Long expectedMaturityAmount,
            BigDecimal prematurePenaltyRatePercentage) {
        this.account = account;
        this.principalAmount = principalAmount;
        this.tenureMonths = tenureMonths;
        this.tenureDays = tenureDays;
        this.annualInterestRate = annualInterestRate;
        this.bookingDate = bookingDate;
        this.maturityDate = maturityDate;
        this.maturityInstruction =
                maturityInstruction != null ? maturityInstruction : MaturityInstruction.RENEW_PRINCIPAL_AND_INTEREST;
        this.maturityPayoutAccount = maturityPayoutAccount;
        this.expectedMaturityAmount = expectedMaturityAmount;
        this.prematurePenaltyRatePercentage =
                prematurePenaltyRatePercentage != null ? prematurePenaltyRatePercentage : new BigDecimal("1.00");
        this.depositStatus = DepositStatus.ACTIVE;
        this.accruedInterestCumulative = 0L;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Long getPrincipalAmount() {
        return principalAmount;
    }

    public void setPrincipalAmount(Long principalAmount) {
        this.principalAmount = principalAmount;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public void setTenureMonths(int tenureMonths) {
        this.tenureMonths = tenureMonths;
    }

    public int getTenureDays() {
        return tenureDays;
    }

    public void setTenureDays(int tenureDays) {
        this.tenureDays = tenureDays;
    }

    public BigDecimal getAnnualInterestRate() {
        return annualInterestRate;
    }

    public void setAnnualInterestRate(BigDecimal annualInterestRate) {
        this.annualInterestRate = annualInterestRate;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(LocalDate bookingDate) {
        this.bookingDate = bookingDate;
    }

    public LocalDate getMaturityDate() {
        return maturityDate;
    }

    public void setMaturityDate(LocalDate maturityDate) {
        this.maturityDate = maturityDate;
    }

    public MaturityInstruction getMaturityInstruction() {
        return maturityInstruction;
    }

    public void setMaturityInstruction(MaturityInstruction maturityInstruction) {
        this.maturityInstruction = maturityInstruction;
    }

    public Account getMaturityPayoutAccount() {
        return maturityPayoutAccount;
    }

    public void setMaturityPayoutAccount(Account maturityPayoutAccount) {
        this.maturityPayoutAccount = maturityPayoutAccount;
    }

    public Long getAccruedInterestCumulative() {
        return accruedInterestCumulative;
    }

    public void setAccruedInterestCumulative(Long accruedInterestCumulative) {
        this.accruedInterestCumulative = accruedInterestCumulative;
    }

    public Long getExpectedMaturityAmount() {
        return expectedMaturityAmount;
    }

    public void setExpectedMaturityAmount(Long expectedMaturityAmount) {
        this.expectedMaturityAmount = expectedMaturityAmount;
    }

    public BigDecimal getPrematurePenaltyRatePercentage() {
        return prematurePenaltyRatePercentage;
    }

    public void setPrematurePenaltyRatePercentage(BigDecimal prematurePenaltyRatePercentage) {
        this.prematurePenaltyRatePercentage = prematurePenaltyRatePercentage;
    }

    public DepositStatus getDepositStatus() {
        return depositStatus;
    }

    public void setDepositStatus(DepositStatus depositStatus) {
        this.depositStatus = depositStatus;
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
}

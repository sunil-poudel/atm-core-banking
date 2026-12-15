package com.atm.cbs.deposit.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "recurring_deposit")
public class RecurringDeposit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;

    @Column(name = "monthly_instalment_amount", nullable = false)
    private Long monthlyInstalmentAmount;

    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;

    @Column(name = "annual_interest_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal annualInterestRate;

    @Column(name = "instalment_day_of_month", nullable = false)
    private int instalmentDayOfMonth = 1;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Column(name = "maturity_date", nullable = false)
    private LocalDate maturityDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "funding_account_id", nullable = false)
    private Account fundingAccount;

    @Column(name = "accrued_interest_cumulative", nullable = false)
    private Long accruedInterestCumulative = 0L;

    @Column(name = "expected_maturity_amount", nullable = false)
    private Long expectedMaturityAmount;

    @Column(name = "total_instalments_paid", nullable = false)
    private int totalInstalmentsPaid = 0;

    @Column(name = "missed_instalments_count", nullable = false)
    private int missedInstalmentsCount = 0;

    @Column(name = "missed_instalment_penalty_fee", nullable = false)
    private Long missedInstalmentPenaltyFee = 500L;

    @Enumerated(EnumType.STRING)
    @Column(name = "deposit_status", nullable = false, length = 32)
    private DepositStatus depositStatus = DepositStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public RecurringDeposit() {}

    public RecurringDeposit(
            Account account,
            Long monthlyInstalmentAmount,
            int tenureMonths,
            BigDecimal annualInterestRate,
            int instalmentDayOfMonth,
            LocalDate bookingDate,
            LocalDate maturityDate,
            Account fundingAccount,
            Long expectedMaturityAmount) {
        this.account = account;
        this.monthlyInstalmentAmount = monthlyInstalmentAmount;
        this.tenureMonths = tenureMonths;
        this.annualInterestRate = annualInterestRate;
        this.instalmentDayOfMonth = instalmentDayOfMonth;
        this.bookingDate = bookingDate;
        this.maturityDate = maturityDate;
        this.fundingAccount = fundingAccount;
        this.expectedMaturityAmount = expectedMaturityAmount;
        this.totalInstalmentsPaid = 0;
        this.missedInstalmentsCount = 0;
        this.missedInstalmentPenaltyFee = 500L;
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

    public Long getMonthlyInstalmentAmount() {
        return monthlyInstalmentAmount;
    }

    public void setMonthlyInstalmentAmount(Long monthlyInstalmentAmount) {
        this.monthlyInstalmentAmount = monthlyInstalmentAmount;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public void setTenureMonths(int tenureMonths) {
        this.tenureMonths = tenureMonths;
    }

    public BigDecimal getAnnualInterestRate() {
        return annualInterestRate;
    }

    public void setAnnualInterestRate(BigDecimal annualInterestRate) {
        this.annualInterestRate = annualInterestRate;
    }

    public int getInstalmentDayOfMonth() {
        return instalmentDayOfMonth;
    }

    public void setInstalmentDayOfMonth(int instalmentDayOfMonth) {
        this.instalmentDayOfMonth = instalmentDayOfMonth;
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

    public Account getFundingAccount() {
        return fundingAccount;
    }

    public void setFundingAccount(Account fundingAccount) {
        this.fundingAccount = fundingAccount;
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

    public int getTotalInstalmentsPaid() {
        return totalInstalmentsPaid;
    }

    public void setTotalInstalmentsPaid(int totalInstalmentsPaid) {
        this.totalInstalmentsPaid = totalInstalmentsPaid;
    }

    public int getMissedInstalmentsCount() {
        return missedInstalmentsCount;
    }

    public void setMissedInstalmentsCount(int missedInstalmentsCount) {
        this.missedInstalmentsCount = missedInstalmentsCount;
    }

    public Long getMissedInstalmentPenaltyFee() {
        return missedInstalmentPenaltyFee;
    }

    public void setMissedInstalmentPenaltyFee(Long missedInstalmentPenaltyFee) {
        this.missedInstalmentPenaltyFee = missedInstalmentPenaltyFee;
    }

    public DepositStatus getDepositStatus() {
        return depositStatus;
    }

    public void setDepositStatus(DepositStatus depositStatus) {
        this.depositStatus = depositStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

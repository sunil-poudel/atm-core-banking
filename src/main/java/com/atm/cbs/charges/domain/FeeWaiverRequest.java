package com.atm.cbs.charges.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "fee_waiver_request")
public class FeeWaiverRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fee_schedule_id", nullable = false)
    private FeeSchedule feeSchedule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "waived_amount", nullable = false)
    private Long waivedAmount;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Column(name = "maker_user_id", nullable = false)
    private Long makerUserId;

    @Column(name = "checker_user_id")
    private Long checkerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private FeeWaiverStatus status = FeeWaiverStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected FeeWaiverRequest() {}

    public FeeWaiverRequest(
            FeeSchedule feeSchedule, Account account, Long waivedAmount, String reason, Long makerUserId) {
        this.feeSchedule = feeSchedule;
        this.account = account;
        this.waivedAmount = waivedAmount;
        this.reason = reason;
        this.makerUserId = makerUserId;
        this.status = FeeWaiverStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public FeeSchedule getFeeSchedule() {
        return feeSchedule;
    }

    public void setFeeSchedule(FeeSchedule feeSchedule) {
        this.feeSchedule = feeSchedule;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Long getWaivedAmount() {
        return waivedAmount;
    }

    public void setWaivedAmount(Long waivedAmount) {
        this.waivedAmount = waivedAmount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Long getMakerUserId() {
        return makerUserId;
    }

    public void setMakerUserId(Long makerUserId) {
        this.makerUserId = makerUserId;
    }

    public Long getCheckerUserId() {
        return checkerUserId;
    }

    public void setCheckerUserId(Long checkerUserId) {
        this.checkerUserId = checkerUserId;
    }

    public FeeWaiverStatus getStatus() {
        return status;
    }

    public void setStatus(FeeWaiverStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}

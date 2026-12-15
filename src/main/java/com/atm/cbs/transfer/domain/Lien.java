package com.atm.cbs.transfer.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "lien")
public class Lien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lien_reference", nullable = false, unique = true, length = 64)
    private String lienReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "lien_amount", nullable = false)
    private Long lienAmount;

    @Column(name = "beneficiary_name", nullable = false, length = 128)
    private String beneficiaryName;

    @Column(name = "legal_order_number", length = 128)
    private String legalOrderNumber;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private LienStatus status = LienStatus.ACTIVE;

    @Column(name = "created_by", nullable = false, length = 64)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "lifted_at")
    private Instant liftedAt;

    public Lien() {}

    public Lien(
            String lienReference,
            Account account,
            Long lienAmount,
            String beneficiaryName,
            String legalOrderNumber,
            String reason,
            String createdBy) {
        this.lienReference = lienReference;
        this.account = account;
        this.lienAmount = lienAmount;
        this.beneficiaryName = beneficiaryName;
        this.legalOrderNumber = legalOrderNumber;
        this.reason = reason;
        this.status = LienStatus.ACTIVE;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLienReference() {
        return lienReference;
    }

    public void setLienReference(String lienReference) {
        this.lienReference = lienReference;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Long getLienAmount() {
        return lienAmount;
    }

    public void setLienAmount(Long lienAmount) {
        this.lienAmount = lienAmount;
    }

    public String getBeneficiaryName() {
        return beneficiaryName;
    }

    public void setBeneficiaryName(String beneficiaryName) {
        this.beneficiaryName = beneficiaryName;
    }

    public String getLegalOrderNumber() {
        return legalOrderNumber;
    }

    public void setLegalOrderNumber(String legalOrderNumber) {
        this.legalOrderNumber = legalOrderNumber;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LienStatus getStatus() {
        return status;
    }

    public void setStatus(LienStatus status) {
        this.status = status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLiftedAt() {
        return liftedAt;
    }

    public void setLiftedAt(Instant liftedAt) {
        this.liftedAt = liftedAt;
    }
}

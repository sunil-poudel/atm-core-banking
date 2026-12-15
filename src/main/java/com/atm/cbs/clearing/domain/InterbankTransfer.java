package com.atm.cbs.clearing.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "interbank_transfer")
public class InterbankTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transfer_reference", nullable = false, unique = true, length = 64)
    private String transferReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clearing_batch_id")
    private ClearingBatch clearingBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_account_id")
    private Account sourceAccount;

    @Column(name = "beneficiary_account_number", nullable = false, length = 64)
    private String beneficiaryAccountNumber;

    @Column(name = "beneficiary_name", nullable = false, length = 128)
    private String beneficiaryName;

    @Column(name = "beneficiary_bank_routing", nullable = false, length = 32)
    private String beneficiaryBankRouting;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 16)
    private ClearingDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private InterbankTransferStatus status = InterbankTransferStatus.INITIATED;

    @Column(name = "return_reason_code", length = 32)
    private String returnReasonCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected InterbankTransfer() {}

    public InterbankTransfer(
            String transferReference,
            Account sourceAccount,
            String beneficiaryAccountNumber,
            String beneficiaryName,
            String beneficiaryBankRouting,
            Long amount,
            String currency,
            ClearingDirection direction) {
        this.transferReference = transferReference;
        this.sourceAccount = sourceAccount;
        this.beneficiaryAccountNumber = beneficiaryAccountNumber;
        this.beneficiaryName = beneficiaryName;
        this.beneficiaryBankRouting = beneficiaryBankRouting;
        this.amount = amount;
        this.currency = currency != null ? currency : "USD";
        this.direction = direction;
        this.status = InterbankTransferStatus.INITIATED;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTransferReference() {
        return transferReference;
    }

    public void setTransferReference(String transferReference) {
        this.transferReference = transferReference;
    }

    public ClearingBatch getClearingBatch() {
        return clearingBatch;
    }

    public void setClearingBatch(ClearingBatch clearingBatch) {
        this.clearingBatch = clearingBatch;
    }

    public Account getSourceAccount() {
        return sourceAccount;
    }

    public void setSourceAccount(Account sourceAccount) {
        this.sourceAccount = sourceAccount;
    }

    public String getBeneficiaryAccountNumber() {
        return beneficiaryAccountNumber;
    }

    public void setBeneficiaryAccountNumber(String beneficiaryAccountNumber) {
        this.beneficiaryAccountNumber = beneficiaryAccountNumber;
    }

    public String getBeneficiaryName() {
        return beneficiaryName;
    }

    public void setBeneficiaryName(String beneficiaryName) {
        this.beneficiaryName = beneficiaryName;
    }

    public String getBeneficiaryBankRouting() {
        return beneficiaryBankRouting;
    }

    public void setBeneficiaryBankRouting(String beneficiaryBankRouting) {
        this.beneficiaryBankRouting = beneficiaryBankRouting;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public ClearingDirection getDirection() {
        return direction;
    }

    public void setDirection(ClearingDirection direction) {
        this.direction = direction;
    }

    public InterbankTransferStatus getStatus() {
        return status;
    }

    public void setStatus(InterbankTransferStatus status) {
        this.status = status;
    }

    public String getReturnReasonCode() {
        return returnReasonCode;
    }

    public void setReturnReasonCode(String returnReasonCode) {
        this.returnReasonCode = returnReasonCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

package com.atm.cbs.cheque.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "cheque_leaf",
        uniqueConstraints = {@UniqueConstraint(columnNames = {"account_id", "leaf_number"})})
public class ChequeLeaf {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cheque_book_id", nullable = false)
    private ChequeBook chequeBook;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "leaf_number", nullable = false)
    private Long leafNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "cheque_status", nullable = false, length = 32)
    private ChequeLeafStatus chequeStatus = ChequeLeafStatus.UNUSED;

    @Column(name = "amount")
    private Long amount;

    @Column(name = "presentment_date")
    private LocalDate presentmentDate;

    @Column(name = "clearing_date")
    private LocalDate clearingDate;

    @Column(name = "stop_reason", length = 255)
    private String stopReason;

    @Column(name = "stopped_at")
    private Instant stoppedAt;

    @Column(name = "stopped_by", length = 64)
    private String stoppedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public ChequeLeaf() {}

    public ChequeLeaf(ChequeBook chequeBook, Account account, Long leafNumber) {
        this.chequeBook = chequeBook;
        this.account = account;
        this.leafNumber = leafNumber;
        this.chequeStatus = ChequeLeafStatus.UNUSED;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ChequeBook getChequeBook() {
        return chequeBook;
    }

    public void setChequeBook(ChequeBook chequeBook) {
        this.chequeBook = chequeBook;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Long getLeafNumber() {
        return leafNumber;
    }

    public void setLeafNumber(Long leafNumber) {
        this.leafNumber = leafNumber;
    }

    public ChequeLeafStatus getChequeStatus() {
        return chequeStatus;
    }

    public void setChequeStatus(ChequeLeafStatus chequeStatus) {
        this.chequeStatus = chequeStatus;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public LocalDate getPresentmentDate() {
        return presentmentDate;
    }

    public void setPresentmentDate(LocalDate presentmentDate) {
        this.presentmentDate = presentmentDate;
    }

    public LocalDate getClearingDate() {
        return clearingDate;
    }

    public void setClearingDate(LocalDate clearingDate) {
        this.clearingDate = clearingDate;
    }

    public String getStopReason() {
        return stopReason;
    }

    public void setStopReason(String stopReason) {
        this.stopReason = stopReason;
    }

    public Instant getStoppedAt() {
        return stoppedAt;
    }

    public void setStoppedAt(Instant stoppedAt) {
        this.stoppedAt = stoppedAt;
    }

    public String getStoppedBy() {
        return stoppedBy;
    }

    public void setStoppedBy(String stoppedBy) {
        this.stoppedBy = stoppedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

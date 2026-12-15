package com.atm.cbs.cheque.domain;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "cheque_book")
public class ChequeBook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "book_number", nullable = false, unique = true, length = 32)
    private String bookNumber;

    @Column(name = "start_leaf_number", nullable = false)
    private Long startLeafNumber;

    @Column(name = "end_leaf_number", nullable = false)
    private Long endLeafNumber;

    @Column(name = "leaf_count", nullable = false)
    private int leafCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ChequeBookStatus status = ChequeBookStatus.ACTIVE;

    @Column(name = "issued_date", nullable = false)
    private LocalDate issuedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public ChequeBook() {}

    public ChequeBook(
            Account account,
            String bookNumber,
            Long startLeafNumber,
            Long endLeafNumber,
            int leafCount,
            LocalDate issuedDate) {
        this.account = account;
        this.bookNumber = bookNumber;
        this.startLeafNumber = startLeafNumber;
        this.endLeafNumber = endLeafNumber;
        this.leafCount = leafCount;
        this.status = ChequeBookStatus.ACTIVE;
        this.issuedDate = issuedDate;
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

    public String getBookNumber() {
        return bookNumber;
    }

    public void setBookNumber(String bookNumber) {
        this.bookNumber = bookNumber;
    }

    public Long getStartLeafNumber() {
        return startLeafNumber;
    }

    public void setStartLeafNumber(Long startLeafNumber) {
        this.startLeafNumber = startLeafNumber;
    }

    public Long getEndLeafNumber() {
        return endLeafNumber;
    }

    public void setEndLeafNumber(Long endLeafNumber) {
        this.endLeafNumber = endLeafNumber;
    }

    public int getLeafCount() {
        return leafCount;
    }

    public void setLeafCount(int leafCount) {
        this.leafCount = leafCount;
    }

    public ChequeBookStatus getStatus() {
        return status;
    }

    public void setStatus(ChequeBookStatus status) {
        this.status = status;
    }

    public LocalDate getIssuedDate() {
        return issuedDate;
    }

    public void setIssuedDate(LocalDate issuedDate) {
        this.issuedDate = issuedDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

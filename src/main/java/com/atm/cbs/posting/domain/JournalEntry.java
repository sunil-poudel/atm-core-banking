package com.atm.cbs.posting.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "journal_entry")
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false)
    private JournalBatch batch;

    @Column(name = "entry_reference", nullable = false, unique = true, length = 64)
    private String entryReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_code", nullable = false, length = 32)
    private TransactionCode transactionCode;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Column(name = "value_date", nullable = false)
    private LocalDate valueDate;

    @Column(name = "narrative", nullable = false, length = 255)
    private String narrative;

    @Column(name = "is_reversed", nullable = false)
    private boolean isReversed = false;

    @Column(name = "reversed_by_entry_id")
    private Long reversedByEntryId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected JournalEntry() {}

    public JournalEntry(
            JournalBatch batch,
            String entryReference,
            TransactionCode transactionCode,
            LocalDate businessDate,
            LocalDate valueDate,
            String narrative) {
        this.batch = batch;
        this.entryReference = entryReference;
        this.transactionCode = transactionCode;
        this.businessDate = businessDate;
        this.valueDate = valueDate;
        this.narrative = narrative;
        this.isReversed = false;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public JournalBatch getBatch() {
        return batch;
    }

    public void setBatch(JournalBatch batch) {
        this.batch = batch;
    }

    public String getEntryReference() {
        return entryReference;
    }

    public void setEntryReference(String entryReference) {
        this.entryReference = entryReference;
    }

    public TransactionCode getTransactionCode() {
        return transactionCode;
    }

    public void setTransactionCode(TransactionCode transactionCode) {
        this.transactionCode = transactionCode;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public LocalDate getValueDate() {
        return valueDate;
    }

    public void setValueDate(LocalDate valueDate) {
        this.valueDate = valueDate;
    }

    public String getNarrative() {
        return narrative;
    }

    public void setNarrative(String narrative) {
        this.narrative = narrative;
    }

    public boolean isReversed() {
        return isReversed;
    }

    public void setReversed(boolean reversed) {
        isReversed = reversed;
    }

    public Long getReversedByEntryId() {
        return reversedByEntryId;
    }

    public void setReversedByEntryId(Long reversedByEntryId) {
        this.reversedByEntryId = reversedByEntryId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

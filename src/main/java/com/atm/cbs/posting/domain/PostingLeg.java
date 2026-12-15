package com.atm.cbs.posting.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "posting_leg")
public class PostingLeg {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "journal_entry_id", nullable = false)
    private JournalEntry journalEntry;

    @Column(name = "leg_sequence", nullable = false)
    private int legSequence;

    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "gl_account_number", nullable = false, length = 16)
    private String glAccountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 6)
    private DebitCredit direction;

    @Column(name = "amount", nullable = false)
    private Long amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "narrative", length = 255)
    private String narrative;

    protected PostingLeg() {}

    public PostingLeg(
            JournalEntry journalEntry,
            int legSequence,
            Long accountId,
            String glAccountNumber,
            DebitCredit direction,
            Long amount,
            String currency,
            String narrative) {
        this.journalEntry = journalEntry;
        this.legSequence = legSequence;
        this.accountId = accountId;
        this.glAccountNumber = glAccountNumber;
        this.direction = direction;
        this.amount = amount;
        this.currency = currency != null ? currency : "USD";
        this.narrative = narrative;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public JournalEntry getJournalEntry() {
        return journalEntry;
    }

    public void setJournalEntry(JournalEntry journalEntry) {
        this.journalEntry = journalEntry;
    }

    public int getLegSequence() {
        return legSequence;
    }

    public void setLegSequence(int legSequence) {
        this.legSequence = legSequence;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getGlAccountNumber() {
        return glAccountNumber;
    }

    public void setGlAccountNumber(String glAccountNumber) {
        this.glAccountNumber = glAccountNumber;
    }

    public DebitCredit getDirection() {
        return direction;
    }

    public void setDirection(DebitCredit direction) {
        this.direction = direction;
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

    public String getNarrative() {
        return narrative;
    }

    public void setNarrative(String narrative) {
        this.narrative = narrative;
    }
}

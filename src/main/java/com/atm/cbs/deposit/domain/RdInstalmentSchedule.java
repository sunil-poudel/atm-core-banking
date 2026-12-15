package com.atm.cbs.deposit.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "rd_instalment_schedule")
public class RdInstalmentSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recurring_deposit_id", nullable = false)
    private RecurringDeposit recurringDeposit;

    @Column(name = "instalment_number", nullable = false)
    private int instalmentNumber;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "amount_due", nullable = false)
    private Long amountDue;

    @Column(name = "amount_paid", nullable = false)
    private Long amountPaid = 0L;

    @Column(name = "paid_date")
    private LocalDate paidDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private InstalmentStatus status = InstalmentStatus.PENDING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public RdInstalmentSchedule() {}

    public RdInstalmentSchedule(
            RecurringDeposit recurringDeposit, int instalmentNumber, LocalDate dueDate, Long amountDue) {
        this.recurringDeposit = recurringDeposit;
        this.instalmentNumber = instalmentNumber;
        this.dueDate = dueDate;
        this.amountDue = amountDue;
        this.amountPaid = 0L;
        this.status = InstalmentStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public RecurringDeposit getRecurringDeposit() {
        return recurringDeposit;
    }

    public void setRecurringDeposit(RecurringDeposit recurringDeposit) {
        this.recurringDeposit = recurringDeposit;
    }

    public int getInstalmentNumber() {
        return instalmentNumber;
    }

    public void setInstalmentNumber(int instalmentNumber) {
        this.instalmentNumber = instalmentNumber;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public Long getAmountDue() {
        return amountDue;
    }

    public void setAmountDue(Long amountDue) {
        this.amountDue = amountDue;
    }

    public Long getAmountPaid() {
        return amountPaid;
    }

    public void setAmountPaid(Long amountPaid) {
        this.amountPaid = amountPaid;
    }

    public LocalDate getPaidDate() {
        return paidDate;
    }

    public void setPaidDate(LocalDate paidDate) {
        this.paidDate = paidDate;
    }

    public InstalmentStatus getStatus() {
        return status;
    }

    public void setStatus(InstalmentStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

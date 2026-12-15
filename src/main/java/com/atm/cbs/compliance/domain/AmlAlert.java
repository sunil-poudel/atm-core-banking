package com.atm.cbs.compliance.domain;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.customer.domain.Customer;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "aml_alert")
public class AmlAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "alert_reference", nullable = false, unique = true, length = 64)
    private String alertReference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id")
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 64)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 16)
    private AlertSeverity severity = AlertSeverity.MEDIUM;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "trigger_details", nullable = false, columnDefinition = "jsonb")
    private String triggerDetails;

    @Column(name = "business_date", nullable = false)
    private LocalDate businessDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private AlertStatus status = AlertStatus.OPEN;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AmlAlert() {}

    public AmlAlert(
            String alertReference,
            Customer customer,
            Account account,
            AlertType alertType,
            AlertSeverity severity,
            String triggerDetails,
            LocalDate businessDate) {
        this.alertReference = alertReference;
        this.customer = customer;
        this.account = account;
        this.alertType = alertType;
        this.severity = severity != null ? severity : AlertSeverity.MEDIUM;
        this.triggerDetails = triggerDetails;
        this.businessDate = businessDate;
        this.status = AlertStatus.OPEN;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAlertReference() {
        return alertReference;
    }

    public void setAlertReference(String alertReference) {
        this.alertReference = alertReference;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public AlertType getAlertType() {
        return alertType;
    }

    public void setAlertType(AlertType alertType) {
        this.alertType = alertType;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public String getTriggerDetails() {
        return triggerDetails;
    }

    public void setTriggerDetails(String triggerDetails) {
        this.triggerDetails = triggerDetails;
    }

    public LocalDate getBusinessDate() {
        return businessDate;
    }

    public void setBusinessDate(LocalDate businessDate) {
        this.businessDate = businessDate;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public void setStatus(AlertStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

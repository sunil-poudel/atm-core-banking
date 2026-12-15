package com.atm.cbs.organization.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "system_business_date")
public class SystemBusinessDate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "current_business_date", nullable = false)
    private LocalDate currentBusinessDate;

    @Column(name = "system_status", nullable = false, length = 32)
    private String systemStatus;

    @Column(name = "previous_business_date")
    private LocalDate previousBusinessDate;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false, length = 64)
    private String updatedBy;

    public SystemBusinessDate() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getCurrentBusinessDate() {
        return currentBusinessDate;
    }

    public void setCurrentBusinessDate(LocalDate currentBusinessDate) {
        this.currentBusinessDate = currentBusinessDate;
    }

    public String getSystemStatus() {
        return systemStatus;
    }

    public void setSystemStatus(String systemStatus) {
        this.systemStatus = systemStatus;
    }

    public LocalDate getPreviousBusinessDate() {
        return previousBusinessDate;
    }

    public void setPreviousBusinessDate(LocalDate previousBusinessDate) {
        this.previousBusinessDate = previousBusinessDate;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }
}

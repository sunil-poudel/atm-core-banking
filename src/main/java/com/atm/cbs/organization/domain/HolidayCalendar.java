package com.atm.cbs.organization.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "holiday_calendar")
public class HolidayCalendar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "holiday_date", nullable = false, unique = true)
    private LocalDate holidayDate;

    @Column(name = "holiday_name", nullable = false, length = 128)
    private String holidayName;

    @Column(name = "is_annual_recurring", nullable = false)
    private boolean annualRecurring;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public HolidayCalendar() {}

    public HolidayCalendar(LocalDate holidayDate, String holidayName, boolean annualRecurring) {
        this.holidayDate = holidayDate;
        this.holidayName = holidayName;
        this.annualRecurring = annualRecurring;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getHolidayDate() {
        return holidayDate;
    }

    public String getHolidayName() {
        return holidayName;
    }

    public boolean isAnnualRecurring() {
        return annualRecurring;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

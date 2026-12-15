package com.atm.cbs.organization.repository;

import com.atm.cbs.organization.domain.HolidayCalendar;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HolidayCalendarRepository extends JpaRepository<HolidayCalendar, Long> {

    Optional<HolidayCalendar> findByHolidayDate(LocalDate holidayDate);
}

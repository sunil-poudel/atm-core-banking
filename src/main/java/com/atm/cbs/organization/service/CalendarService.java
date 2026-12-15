package com.atm.cbs.organization.service;

import com.atm.cbs.organization.domain.HolidayCalendar;
import com.atm.cbs.organization.repository.HolidayCalendarRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CalendarService {

    private final HolidayCalendarRepository holidayRepository;

    public CalendarService(HolidayCalendarRepository holidayRepository) {
        this.holidayRepository = holidayRepository;
    }

    public boolean isWorkingDay(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
            return false;
        }
        return !isHoliday(date);
    }

    public boolean isHoliday(LocalDate date) {
        return holidayRepository.findByHolidayDate(date).isPresent();
    }

    public LocalDate getNextWorkingDay(LocalDate fromDate) {
        LocalDate candidate = fromDate.plusDays(1);
        while (!isWorkingDay(candidate)) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }

    @Transactional
    public HolidayCalendar addHoliday(LocalDate holidayDate, String name, boolean recurring) {
        HolidayCalendar holiday = new HolidayCalendar(holidayDate, name, recurring);
        return holidayRepository.save(holiday);
    }
}

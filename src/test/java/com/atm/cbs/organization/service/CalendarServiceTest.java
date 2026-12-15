package com.atm.cbs.organization.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.atm.cbs.organization.domain.HolidayCalendar;
import com.atm.cbs.organization.repository.HolidayCalendarRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CalendarServiceTest {

    @Mock
    private HolidayCalendarRepository holidayRepository;

    private CalendarService calendarService;

    @BeforeEach
    void setUp() {
        calendarService = new CalendarService(holidayRepository);
    }

    @Test
    @DisplayName("Should detect weekend as non-working day")
    void testWeekendDetection() {
        LocalDate saturday = LocalDate.of(2026, 10, 24); // Saturday
        assertThat(saturday.getDayOfWeek()).isEqualTo(DayOfWeek.SATURDAY);
        assertThat(calendarService.isWorkingDay(saturday)).isFalse();

        LocalDate sunday = LocalDate.of(2026, 10, 25); // Sunday
        assertThat(calendarService.isWorkingDay(sunday)).isFalse();
    }

    @Test
    @DisplayName("Should detect regular weekday as working day when not holiday")
    void testRegularWeekday() {
        LocalDate monday = LocalDate.of(2026, 10, 26); // Monday
        when(holidayRepository.findByHolidayDate(monday)).thenReturn(Optional.empty());

        assertThat(calendarService.isWorkingDay(monday)).isTrue();
    }

    @Test
    @DisplayName("Should detect gazetted holiday on weekday as non-working day")
    void testGazettedHoliday() {
        LocalDate friday = LocalDate.of(2026, 12, 25); // Christmas Friday
        HolidayCalendar holiday = new HolidayCalendar(friday, "Christmas Day", true);
        when(holidayRepository.findByHolidayDate(friday)).thenReturn(Optional.of(holiday));

        assertThat(calendarService.isWorkingDay(friday)).isFalse();
        assertThat(calendarService.isHoliday(friday)).isTrue();
    }

    @Test
    @DisplayName("Should calculate next working day skipping weekends and holidays")
    void testNextWorkingDay() {
        LocalDate friday = LocalDate.of(2026, 10, 23); // Friday
        LocalDate monday = LocalDate.of(2026, 10, 26); // Monday

        when(holidayRepository.findByHolidayDate(monday)).thenReturn(Optional.empty());

        LocalDate next = calendarService.getNextWorkingDay(friday);
        assertThat(next).isEqualTo(monday);
    }
}

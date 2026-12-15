package com.atm.cbs.batch.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.atm.cbs.organization.domain.SystemBusinessDate;
import com.atm.cbs.organization.repository.SystemBusinessDateRepository;
import com.atm.cbs.organization.service.CalendarService;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DayRollServiceTest {

    @Mock
    private SystemBusinessDateRepository systemBusinessDateRepository;

    @Mock
    private CalendarService calendarService;

    @InjectMocks
    private DayRollService dayRollService;

    private SystemBusinessDate sbd;

    @BeforeEach
    void setUp() {
        sbd = new SystemBusinessDate();
        sbd.setId(1L);
        sbd.setCurrentBusinessDate(LocalDate.of(2026, 10, 24)); // Friday or active date
        sbd.setSystemStatus("OPEN");
    }

    @Test
    @DisplayName("Roll business day advances current date to next working day and updates previous date")
    void testRollBusinessDay() {
        when(systemBusinessDateRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(sbd));
        LocalDate nextWorkingDay = LocalDate.of(2026, 10, 26); // Monday
        when(calendarService.getNextWorkingDay(LocalDate.of(2026, 10, 24))).thenReturn(nextWorkingDay);

        LocalDate result = dayRollService.rollBusinessDay();

        assertThat(result).isEqualTo(nextWorkingDay);
        assertThat(sbd.getPreviousBusinessDate()).isEqualTo(LocalDate.of(2026, 10, 24));
        assertThat(sbd.getCurrentBusinessDate()).isEqualTo(nextWorkingDay);
        assertThat(sbd.getSystemStatus()).isEqualTo("OPEN");
        verify(systemBusinessDateRepository).save(sbd);
    }
}

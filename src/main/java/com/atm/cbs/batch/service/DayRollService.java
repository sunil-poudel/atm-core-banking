package com.atm.cbs.batch.service;

import com.atm.cbs.organization.domain.SystemBusinessDate;
import com.atm.cbs.organization.repository.SystemBusinessDateRepository;
import com.atm.cbs.organization.service.CalendarService;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DayRollService {

    private final SystemBusinessDateRepository systemBusinessDateRepository;
    private final CalendarService calendarService;

    public DayRollService(SystemBusinessDateRepository systemBusinessDateRepository, CalendarService calendarService) {
        this.systemBusinessDateRepository = systemBusinessDateRepository;
        this.calendarService = calendarService;
    }

    @Transactional
    public LocalDate rollBusinessDay() {
        SystemBusinessDate sbd = systemBusinessDateRepository
                .findFirstByOrderByIdAsc()
                .orElseGet(() -> {
                    SystemBusinessDate created = new SystemBusinessDate();
                    created.setCurrentBusinessDate(LocalDate.now());
                    created.setSystemStatus("OPEN");
                    created.setUpdatedAt(Instant.now());
                    created.setUpdatedBy("SYSTEM");
                    return created;
                });

        LocalDate current = sbd.getCurrentBusinessDate();
        LocalDate nextWorkingDay = calendarService.getNextWorkingDay(current);

        sbd.setPreviousBusinessDate(current);
        sbd.setCurrentBusinessDate(nextWorkingDay);
        sbd.setSystemStatus("OPEN");
        sbd.setUpdatedAt(Instant.now());
        sbd.setUpdatedBy("SYSTEM_EOD");

        systemBusinessDateRepository.save(sbd);
        return nextWorkingDay;
    }
}

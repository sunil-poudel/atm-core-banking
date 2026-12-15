package com.atm.cbs.organization.service;

import com.atm.cbs.common.time.BusinessDateProvider;
import com.atm.cbs.organization.domain.SystemBusinessDate;
import com.atm.cbs.organization.repository.SystemBusinessDateRepository;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class SystemBusinessDateAdapter implements BusinessDateProvider {

    private final SystemBusinessDateRepository repository;

    public SystemBusinessDateAdapter(SystemBusinessDateRepository repository) {
        this.repository = repository;
    }

    @Override
    public LocalDate getBusinessDate() {
        return repository
                .findFirstByOrderByIdAsc()
                .map(SystemBusinessDate::getCurrentBusinessDate)
                .orElse(LocalDate.now());
    }

    @Override
    public LocalDate getPreviousBusinessDate() {
        return repository
                .findFirstByOrderByIdAsc()
                .map(SystemBusinessDate::getPreviousBusinessDate)
                .orElse(LocalDate.now().minusDays(1));
    }

    @Override
    public String getSystemStatus() {
        return repository
                .findFirstByOrderByIdAsc()
                .map(SystemBusinessDate::getSystemStatus)
                .orElse("OPEN");
    }

    @Override
    public Instant getUtcInstant() {
        return Instant.now();
    }
}

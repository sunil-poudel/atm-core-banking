package com.atm.cbs.organization.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.atm.cbs.organization.domain.SystemBusinessDate;
import com.atm.cbs.organization.repository.SystemBusinessDateRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BusinessDateProviderTest {

    @Mock
    private SystemBusinessDateRepository repository;

    @InjectMocks
    private SystemBusinessDateAdapter adapter;

    @Test
    @DisplayName("Should retrieve active business date from persistent system_business_date table")
    void testGetBusinessDate() {
        SystemBusinessDate sbd = new SystemBusinessDate();
        sbd.setId(1L);
        sbd.setCurrentBusinessDate(LocalDate.of(2026, 10, 24));
        sbd.setPreviousBusinessDate(LocalDate.of(2026, 10, 23));
        sbd.setSystemStatus("OPEN");

        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(sbd));

        assertThat(adapter.getBusinessDate()).isEqualTo(LocalDate.of(2026, 10, 24));
        assertThat(adapter.getPreviousBusinessDate()).isEqualTo(LocalDate.of(2026, 10, 23));
        assertThat(adapter.getSystemStatus()).isEqualTo("OPEN");
        assertThat(adapter.getUtcInstant()).isNotNull();
    }
}

package com.atm.cbs.si.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.si.domain.SiFrequency;
import com.atm.cbs.si.domain.SiStatus;
import com.atm.cbs.si.domain.StandingInstruction;
import com.atm.cbs.si.repository.StandingInstructionRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StandingInstructionServiceTest {

    @Mock
    private StandingInstructionRepository siRepository;

    @Mock
    private AccountRepository accountRepository;

    private StandingInstructionService siService;

    @BeforeEach
    void setUp() {
        siService = new StandingInstructionService(siRepository, accountRepository);
    }

    @Test
    @DisplayName("Should successfully create active standing instruction")
    void testCreateStandingInstruction() {
        Account source = new Account();
        source.setId(10L);
        Account dest = new Account();
        dest.setId(20L);

        when(accountRepository.findById(10L)).thenReturn(Optional.of(source));
        when(accountRepository.findById(20L)).thenReturn(Optional.of(dest));
        when(siRepository.save(any(StandingInstruction.class))).thenAnswer(i -> {
            StandingInstruction si = i.getArgument(0);
            si.setId(100L);
            return si;
        });

        StandingInstruction si = siService.createInstruction(
                10L,
                20L,
                25000L, // $250.00
                SiFrequency.MONTHLY,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2027, 11, 1),
                "Monthly Gym Membership",
                "john.doe");

        assertThat(si).isNotNull();
        assertThat(si.getStatus()).isEqualTo(SiStatus.ACTIVE);
        assertThat(si.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 11, 1));
        assertThat(si.getTransferAmount()).isEqualTo(25000L);
        assertThat(si.getFrequency()).isEqualTo(SiFrequency.MONTHLY);
        verify(siRepository).save(any(StandingInstruction.class));
    }

    @Test
    @DisplayName("Should cancel active standing instruction")
    void testCancelStandingInstruction() {
        StandingInstruction si = new StandingInstruction();
        si.setId(100L);
        si.setStatus(SiStatus.ACTIVE);

        when(siRepository.findById(100L)).thenReturn(Optional.of(si));
        when(siRepository.save(any(StandingInstruction.class))).thenAnswer(i -> i.getArgument(0));

        StandingInstruction cancelled = siService.cancelInstruction(100L, "john.doe");

        assertThat(cancelled.getStatus()).isEqualTo(SiStatus.CANCELLED);
        verify(siRepository).save(si);
    }
}

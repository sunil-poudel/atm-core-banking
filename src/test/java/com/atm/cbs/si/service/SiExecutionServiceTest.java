package com.atm.cbs.si.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.si.domain.SiExecutionStatus;
import com.atm.cbs.si.domain.SiFrequency;
import com.atm.cbs.si.domain.SiStatus;
import com.atm.cbs.si.domain.StandingInstruction;
import com.atm.cbs.si.repository.SiExecutionLogRepository;
import com.atm.cbs.si.repository.StandingInstructionRepository;
import com.atm.cbs.transfer.service.TransferService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SiExecutionServiceTest {

    @Mock
    private StandingInstructionRepository siRepository;

    @Mock
    private SiExecutionLogRepository logRepository;

    @Mock
    private TransferService transferService;

    private SiExecutionService siExecutionService;

    @BeforeEach
    void setUp() {
        siExecutionService = new SiExecutionService(siRepository, logRepository, transferService);
    }

    @Test
    @DisplayName("Should successfully execute due instruction and advance next execution date")
    void testExecuteDueInstructionSuccess() {
        Account source = new Account();
        source.setId(10L);
        Account dest = new Account();
        dest.setId(20L);

        StandingInstruction si = new StandingInstruction(
                "SI-REF-001",
                source,
                dest,
                50000L, // $500
                SiFrequency.MONTHLY,
                LocalDate.of(2026, 10, 24),
                LocalDate.of(2026, 10, 24),
                LocalDate.of(2027, 10, 24),
                "Monthly Rent",
                3,
                "alice");
        si.setId(1L);

        when(siRepository.findByNextExecutionDateLessThanEqualAndStatus(LocalDate.of(2026, 10, 24), SiStatus.ACTIVE))
                .thenReturn(List.of(si));
        when(transferService.internalTransfer(10L, 20L, 50000L, "Monthly Rent", "SI", "SYSTEM"))
                .thenReturn(new TransferService.TransferResult("JE-SI-001", 999L, 450000L, 50000L));

        int processed = siExecutionService.executeDueInstructions(LocalDate.of(2026, 10, 24));

        assertThat(processed).isEqualTo(1);
        assertThat(si.getNextExecutionDate()).isEqualTo(LocalDate.of(2026, 11, 24));
        assertThat(si.getConsecutiveFailures()).isZero();
        assertThat(si.getStatus()).isEqualTo(SiStatus.ACTIVE);

        verify(logRepository)
                .save(argThat(log ->
                        log.getExecutionStatus() == SiExecutionStatus.SUCCESS && log.getJournalEntryId() == 999L));
        verify(siRepository).save(si);
    }

    @Test
    @DisplayName("Should suspend instruction when consecutive failures reach max retries")
    void testSuspendOnMaxConsecutiveFailures() {
        Account source = new Account();
        source.setId(10L);
        source.setAccountNumber("ACC-10");
        Account dest = new Account();
        dest.setId(20L);

        StandingInstruction si = new StandingInstruction(
                "SI-REF-002",
                source,
                dest,
                50000L,
                SiFrequency.MONTHLY,
                LocalDate.of(2026, 10, 24),
                LocalDate.of(2026, 10, 24),
                null,
                "Subscription",
                3, // max 3 retries
                "alice");
        si.setId(2L);
        si.setConsecutiveFailures(2); // already failed twice! 3rd failure should suspend it

        when(siRepository.findByNextExecutionDateLessThanEqualAndStatus(LocalDate.of(2026, 10, 24), SiStatus.ACTIVE))
                .thenReturn(List.of(si));
        when(transferService.internalTransfer(10L, 20L, 50000L, "Subscription", "SI", "SYSTEM"))
                .thenThrow(new InsufficientFundsException("ACC-10", 1000L, 50000L));

        int processed = siExecutionService.executeDueInstructions(LocalDate.of(2026, 10, 24));

        assertThat(processed).isEqualTo(1);
        assertThat(si.getConsecutiveFailures()).isEqualTo(3);
        assertThat(si.getStatus()).isEqualTo(SiStatus.SUSPENDED);

        verify(logRepository)
                .save(argThat(log -> log.getExecutionStatus() == SiExecutionStatus.FAILED_INSUFFICIENT_FUNDS));
        verify(siRepository).save(si);
    }
}

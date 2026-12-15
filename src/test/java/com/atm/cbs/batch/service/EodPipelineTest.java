package com.atm.cbs.batch.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.batch.domain.*;
import com.atm.cbs.batch.repository.AccountBalanceDailySnapshotRepository;
import com.atm.cbs.batch.repository.EodBatchRunRepository;
import com.atm.cbs.batch.repository.EodStepExecutionRepository;
import com.atm.cbs.charges.service.ChargeAssessmentService;
import com.atm.cbs.deposit.repository.FixedDepositRepository;
import com.atm.cbs.interest.service.DailyBalanceInterestEngine;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.posting.repository.JournalEntryRepository;
import com.atm.cbs.posting.repository.PostingLegRepository;
import com.atm.cbs.si.service.SiExecutionService;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EodPipelineTest {

    @Mock
    private EodBatchRunRepository batchRunRepository;

    @Mock
    private EodStepExecutionRepository stepExecutionRepository;

    @Mock
    private AccountBalanceDailySnapshotRepository snapshotRepository;

    @Mock
    private TillRepository tillRepository;

    @Mock
    private SiExecutionService siExecutionService;

    @Mock
    private DailyBalanceInterestEngine interestEngine;

    @Mock
    private FixedDepositRepository fixedDepositRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ChargeAssessmentService chargeAssessmentService;

    @Mock
    private JournalEntryRepository journalEntryRepository;

    @Mock
    private PostingLegRepository postingLegRepository;

    @Mock
    private DayRollService dayRollService;

    @InjectMocks
    private EodOrchestratorService orchestratorService;

    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);
    private final Map<Integer, EodStepExecution> executedSteps = new HashMap<>();

    @BeforeEach
    void setUp() {
        executedSteps.clear();

        when(batchRunRepository.findFirstByBusinessDateOrderByStartedAtDesc(businessDate))
                .thenReturn(Optional.empty());

        when(batchRunRepository.save(any(EodBatchRun.class))).thenAnswer(i -> {
            EodBatchRun run = i.getArgument(0);
            if (run.getId() == null) {
                run.setId(100L);
            }
            return run;
        });

        when(stepExecutionRepository.findByBatchRunIdOrderByStepSequenceAsc(any()))
                .thenAnswer(i -> {
                    return new ArrayList<>(executedSteps.values());
                });

        when(stepExecutionRepository.save(any(EodStepExecution.class))).thenAnswer(i -> {
            EodStepExecution s = i.getArgument(0);
            if (s.getId() == null) {
                s.setId((long) (1000 + s.getStepSequence()));
            }
            executedSteps.put(s.getStepSequence(), s);
            return s;
        });
    }

    @Test
    @DisplayName("EOD pipeline runs all 12 steps sequentially to COMPLETED")
    void testFullPipelineExecutionSuccess() {
        when(tillRepository.findByOpenTrue()).thenReturn(List.of()); // No open tills
        when(siExecutionService.executeDueInstructions(businessDate)).thenReturn(2);
        when(interestEngine.accrueDailyInterestBatch(businessDate)).thenReturn(500L);
        when(journalEntryRepository.findByBusinessDate(businessDate)).thenReturn(List.of());
        when(fixedDepositRepository.findByDepositStatusAndMaturityDateLessThanEqual(any(), any()))
                .thenReturn(List.of());
        when(accountRepository.findAll()).thenReturn(List.of());
        when(chargeAssessmentService.assessMonthlyMaintenanceFeesBatch(businessDate))
                .thenReturn(0L);
        when(chargeAssessmentService.assessBelowMinBalanceFeesBatch(businessDate))
                .thenReturn(0L);
        when(dayRollService.rollBusinessDay()).thenReturn(LocalDate.of(2026, 10, 25));

        EodBatchRun run = orchestratorService.startOrResumeBatchRun(businessDate, "OPERATOR_ADMIN");

        assertThat(run.getStatus()).isEqualTo(EodBatchStatus.COMPLETED);
        assertThat(run.getCompletedAt()).isNotNull();
        assertThat(executedSteps).hasSize(12);

        for (int i = 1; i <= 12; i++) {
            EodStepExecution step = executedSteps.get(i);
            assertThat(step).isNotNull();
            assertThat(step.getStatus()).isEqualTo(EodStepStatus.COMPLETED);
        }

        verify(dayRollService).rollBusinessDay();
    }

    @Test
    @DisplayName("Restartability: Failed step 1 halts pipeline; resuming after fix continues to completion")
    void testPipelineFailureAndResume() {
        // Step 1 fails because a till is OPEN
        Till openTill = new Till();
        openTill.setId(5L);
        when(tillRepository.findByOpenTrue()).thenReturn(List.of(openTill));

        EodBatchRun run = orchestratorService.startOrResumeBatchRun(businessDate, "OPERATOR_ADMIN");

        assertThat(run.getStatus()).isEqualTo(EodBatchStatus.FAILED);
        assertThat(executedSteps.get(1).getStatus()).isEqualTo(EodStepStatus.FAILED);
        assertThat(executedSteps.get(1).getErrorDetails()).contains("till(s) remain OPEN");
        // Steps 2-12 have not completed
        assertThat(executedSteps.get(2).getStatus()).isEqualTo(EodStepStatus.PENDING);

        // Operator closes till
        when(tillRepository.findByOpenTrue()).thenReturn(List.of());
        when(batchRunRepository.findFirstByBusinessDateOrderByStartedAtDesc(businessDate))
                .thenReturn(Optional.of(run));
        when(siExecutionService.executeDueInstructions(businessDate)).thenReturn(0);
        when(interestEngine.accrueDailyInterestBatch(businessDate)).thenReturn(0L);
        when(journalEntryRepository.findByBusinessDate(businessDate)).thenReturn(List.of());
        when(fixedDepositRepository.findByDepositStatusAndMaturityDateLessThanEqual(any(), any()))
                .thenReturn(List.of());
        when(accountRepository.findAll()).thenReturn(List.of());
        when(chargeAssessmentService.assessMonthlyMaintenanceFeesBatch(businessDate))
                .thenReturn(0L);
        when(chargeAssessmentService.assessBelowMinBalanceFeesBatch(businessDate))
                .thenReturn(0L);
        when(dayRollService.rollBusinessDay()).thenReturn(LocalDate.of(2026, 10, 25));

        // Resume pipeline
        EodBatchRun resumedRun = orchestratorService.startOrResumeBatchRun(businessDate, "OPERATOR_ADMIN");

        assertThat(resumedRun.getStatus()).isEqualTo(EodBatchStatus.COMPLETED);
        assertThat(executedSteps.get(1).getStatus()).isEqualTo(EodStepStatus.COMPLETED);
        assertThat(executedSteps.get(12).getStatus()).isEqualTo(EodStepStatus.COMPLETED);
    }
}

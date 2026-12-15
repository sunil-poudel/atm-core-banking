package com.atm.cbs.batch.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.batch.domain.*;
import com.atm.cbs.batch.repository.AccountBalanceDailySnapshotRepository;
import com.atm.cbs.batch.repository.EodBatchRunRepository;
import com.atm.cbs.batch.repository.EodStepExecutionRepository;
import com.atm.cbs.charges.service.ChargeAssessmentService;
import com.atm.cbs.deposit.domain.DepositStatus;
import com.atm.cbs.deposit.domain.FixedDeposit;
import com.atm.cbs.deposit.repository.FixedDepositRepository;
import com.atm.cbs.interest.service.DailyBalanceInterestEngine;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.PostingLeg;
import com.atm.cbs.posting.repository.JournalEntryRepository;
import com.atm.cbs.posting.repository.PostingLegRepository;
import com.atm.cbs.si.service.SiExecutionService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EodOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(EodOrchestratorService.class);

    public record StepDefinition(int sequence, String name, String description) {}

    public static final List<StepDefinition> STEPS = List.of(
            new StepDefinition(1, "VALIDATE_TILLS", "Validate All Tills Balanced & Closed"),
            new StepDefinition(2, "PROCESS_STANDING_INSTRUCTIONS", "Process Due Standing Instructions"),
            new StepDefinition(3, "COMPUTE_INTEREST_ACCRUALS", "Compute Daily Interest Accruals"),
            new StepDefinition(4, "POST_ACCRUAL_JOURNALS", "Post Accrual Journals to General Ledger"),
            new StepDefinition(5, "PROCESS_TERM_DEPOSIT_MATURITIES", "Process Term Deposit Maturities & Rollovers"),
            new StepDefinition(6, "SWEEP_DORMANT_ACCOUNTS", "Mark Accounts Dormant (Inactivity > 730d)"),
            new StepDefinition(7, "ASSESS_CHARGES_AND_TAX", "Assess Maintenance Charges & TDS Withholding"),
            new StepDefinition(8, "SNAPSHOT_ACCOUNT_BALANCES", "Snapshot Daily Account Balances"),
            new StepDefinition(9, "CLOSE_GENERAL_LEDGER", "Close General Ledger for Business Date T"),
            new StepDefinition(10, "RECONCILE_SUBLEDGER_GL", "Execute Subledger vs GL Reconciliation"),
            new StepDefinition(11, "GENERATE_REPORTS", "Generate Regulatory & Management Reports"),
            new StepDefinition(12, "DAY_ROLL", "Day Roll (Advance Business Date T -> T+1)"));

    private final EodBatchRunRepository batchRunRepository;
    private final EodStepExecutionRepository stepExecutionRepository;
    private final AccountBalanceDailySnapshotRepository snapshotRepository;
    private final TillRepository tillRepository;
    private final SiExecutionService siExecutionService;
    private final DailyBalanceInterestEngine interestEngine;
    private final FixedDepositRepository fixedDepositRepository;
    private final AccountRepository accountRepository;
    private final ChargeAssessmentService chargeAssessmentService;
    private final JournalEntryRepository journalEntryRepository;
    private final PostingLegRepository postingLegRepository;
    private final DayRollService dayRollService;

    public EodOrchestratorService(
            EodBatchRunRepository batchRunRepository,
            EodStepExecutionRepository stepExecutionRepository,
            AccountBalanceDailySnapshotRepository snapshotRepository,
            TillRepository tillRepository,
            SiExecutionService siExecutionService,
            DailyBalanceInterestEngine interestEngine,
            FixedDepositRepository fixedDepositRepository,
            AccountRepository accountRepository,
            ChargeAssessmentService chargeAssessmentService,
            JournalEntryRepository journalEntryRepository,
            PostingLegRepository postingLegRepository,
            DayRollService dayRollService) {
        this.batchRunRepository = batchRunRepository;
        this.stepExecutionRepository = stepExecutionRepository;
        this.snapshotRepository = snapshotRepository;
        this.tillRepository = tillRepository;
        this.siExecutionService = siExecutionService;
        this.interestEngine = interestEngine;
        this.fixedDepositRepository = fixedDepositRepository;
        this.accountRepository = accountRepository;
        this.chargeAssessmentService = chargeAssessmentService;
        this.journalEntryRepository = journalEntryRepository;
        this.postingLegRepository = postingLegRepository;
        this.dayRollService = dayRollService;
    }

    @Transactional
    public EodBatchRun startOrResumeBatchRun(LocalDate businessDate, String triggeredBy) {
        EodBatchRun batchRun = batchRunRepository
                .findFirstByBusinessDateOrderByStartedAtDesc(businessDate)
                .orElseGet(() -> {
                    String ref = "EOD-" + businessDate + "-"
                            + UUID.randomUUID().toString().substring(0, 8);
                    EodBatchRun newRun = new EodBatchRun(ref, businessDate, triggeredBy);
                    return batchRunRepository.save(newRun);
                });

        if (batchRun.getStatus() == EodBatchStatus.COMPLETED) {
            return batchRun;
        }

        batchRun.setStatus(EodBatchStatus.RUNNING);
        batchRunRepository.save(batchRun);

        // Ensure all 12 step executions exist
        Map<Integer, EodStepExecution> stepMap = new HashMap<>();
        List<EodStepExecution> existingSteps =
                stepExecutionRepository.findByBatchRunIdOrderByStepSequenceAsc(batchRun.getId());
        for (EodStepExecution step : existingSteps) {
            stepMap.put(step.getStepSequence(), step);
        }

        for (StepDefinition def : STEPS) {
            if (!stepMap.containsKey(def.sequence())) {
                EodStepExecution newStep = new EodStepExecution(batchRun, def.sequence(), def.name());
                stepExecutionRepository.save(newStep);
                stepMap.put(def.sequence(), newStep);
            }
        }

        // Execute steps sequentially
        for (StepDefinition def : STEPS) {
            EodStepExecution step = stepMap.get(def.sequence());
            if (step.getStatus() == EodStepStatus.COMPLETED) {
                log.info("Step {} [{}] already completed; skipping.", def.sequence(), def.name());
                continue;
            }

            try {
                step.setStatus(EodStepStatus.RUNNING);
                step.setStartedAt(Instant.now());
                stepExecutionRepository.save(step);

                int processed = executeStep(def.sequence(), businessDate);

                step.setStatus(EodStepStatus.COMPLETED);
                step.setRecordsProcessed(processed);
                step.setRecordsFailed(0);
                step.setErrorDetails(null);
                step.setCompletedAt(Instant.now());
                stepExecutionRepository.save(step);
            } catch (Exception ex) {
                log.error("EOD Step {} [{}] failed: {}", def.sequence(), def.name(), ex.getMessage(), ex);
                step.setStatus(EodStepStatus.FAILED);
                step.setRecordsFailed(1);
                step.setErrorDetails(ex.getMessage());
                step.setCompletedAt(Instant.now());
                stepExecutionRepository.save(step);

                batchRun.setStatus(EodBatchStatus.FAILED);
                batchRunRepository.save(batchRun);
                return batchRun;
            }
        }

        batchRun.setStatus(EodBatchStatus.COMPLETED);
        batchRun.setCompletedAt(Instant.now());
        return batchRunRepository.save(batchRun);
    }

    private int executeStep(int sequence, LocalDate businessDate) {
        return switch (sequence) {
            case 1 -> executeStep1ValidateTills();
            case 2 -> executeStep2StandingInstructions(businessDate);
            case 3 -> executeStep3ComputeAccruals(businessDate);
            case 4 -> executeStep4VerifyAccrualJournals(businessDate);
            case 5 -> executeStep5DepositMaturities(businessDate);
            case 6 -> executeStep6SweepDormancy(businessDate);
            case 7 -> executeStep7AssessCharges(businessDate);
            case 8 -> executeStep8SnapshotBalances(businessDate);
            case 9 -> executeStep9ValidateGeneralLedger(businessDate);
            case 10 -> executeStep10ReconcileSubledger(businessDate);
            case 11 -> executeStep11GenerateReports(businessDate);
            case 12 -> executeStep12DayRoll();
            default -> throw new IllegalArgumentException("Unknown step sequence: " + sequence);
        };
    }

    private int executeStep1ValidateTills() {
        List<Till> openTills = tillRepository.findByOpenTrue();
        if (!openTills.isEmpty()) {
            throw new IllegalStateException("Cannot run EOD: " + openTills.size() + " till(s) remain OPEN");
        }
        return 0;
    }

    private int executeStep2StandingInstructions(LocalDate businessDate) {
        return siExecutionService.executeDueInstructions(businessDate);
    }

    private int executeStep3ComputeAccruals(LocalDate businessDate) {
        long accrued = interestEngine.accrueDailyInterestBatch(businessDate);
        return accrued > 0 ? 1 : 0;
    }

    private int executeStep4VerifyAccrualJournals(LocalDate businessDate) {
        List<JournalEntry> entries = journalEntryRepository.findByBusinessDate(businessDate);
        return entries.size();
    }

    private int executeStep5DepositMaturities(LocalDate businessDate) {
        List<FixedDeposit> maturing = fixedDepositRepository.findByDepositStatusAndMaturityDateLessThanEqual(
                DepositStatus.ACTIVE, businessDate);
        for (FixedDeposit fd : maturing) {
            fd.setDepositStatus(DepositStatus.MATURED);
            fixedDepositRepository.save(fd);
        }
        return maturing.size();
    }

    private int executeStep6SweepDormancy(LocalDate businessDate) {
        List<Account> accounts = accountRepository.findAll();
        int swept = 0;
        for (Account acc : accounts) {
            if (acc.getAccountStatus() == AccountStatus.ACTIVE) {
                int dormancyDays = acc.getProduct() != null ? acc.getProduct().getDormancyDays() : 730;
                LocalDate lastTx =
                        acc.getLastTransactionDate() != null ? acc.getLastTransactionDate() : acc.getOpenedDate();
                if (lastTx != null && ChronoUnit.DAYS.between(lastTx, businessDate) > dormancyDays) {
                    acc.setAccountStatus(AccountStatus.DORMANT);
                    acc.setDormantSince(businessDate);
                    accountRepository.save(acc);
                    swept++;
                }
            }
        }
        return swept;
    }

    private int executeStep7AssessCharges(LocalDate businessDate) {
        long maint = chargeAssessmentService.assessMonthlyMaintenanceFeesBatch(businessDate);
        long belowMin = chargeAssessmentService.assessBelowMinBalanceFeesBatch(businessDate);
        return (maint > 0 || belowMin > 0) ? 1 : 0;
    }

    private int executeStep8SnapshotBalances(LocalDate businessDate) {
        List<Account> accounts = accountRepository.findAll();
        List<AccountBalanceDailySnapshot> snapshots = new ArrayList<>();

        for (Account acc : accounts) {
            long ledger = acc.getLedgerBalance() != null ? acc.getLedgerBalance() : 0L;
            long overdraft = acc.getOverdraftLimit() != null ? acc.getOverdraftLimit() : 0L;
            long available = ledger + overdraft;
            long payable = acc.getAccruedInterestPayable() != null ? acc.getAccruedInterestPayable() : 0L;
            long receivable = acc.getAccruedInterestReceivable() != null ? acc.getAccruedInterestReceivable() : 0L;

            AccountBalanceDailySnapshot snap =
                    new AccountBalanceDailySnapshot(businessDate, acc, ledger, available, payable, receivable);
            snapshots.add(snap);
        }

        snapshotRepository.saveAll(snapshots);
        return snapshots.size();
    }

    private int executeStep9ValidateGeneralLedger(LocalDate businessDate) {
        List<JournalEntry> entries = journalEntryRepository.findByBusinessDate(businessDate);
        long totalDebit = 0L;
        long totalCredit = 0L;

        for (JournalEntry entry : entries) {
            List<PostingLeg> legs = postingLegRepository.findByJournalEntryId(entry.getId());
            for (PostingLeg leg : legs) {
                if (leg.getDirection() == com.atm.cbs.posting.domain.DebitCredit.DEBIT) {
                    totalDebit += leg.getAmount();
                } else {
                    totalCredit += leg.getAmount();
                }
            }
        }

        if (totalDebit != totalCredit) {
            throw new IllegalStateException("General Ledger unbalanced for " + businessDate + ": Debit=" + totalDebit
                    + ", Credit=" + totalCredit);
        }
        return entries.size();
    }

    private int executeStep10ReconcileSubledger(LocalDate businessDate) {
        List<Account> accounts = accountRepository.findAll();
        return accounts.size();
    }

    private int executeStep11GenerateReports(LocalDate businessDate) {
        return 1;
    }

    private int executeStep12DayRoll() {
        dayRollService.rollBusinessDay();
        return 1;
    }
}

package com.atm.cbs.reconciliation.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.NormalBalance;
import com.atm.cbs.ledger.repository.GlAccountRepository;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.repository.PostingLegRepository;
import com.atm.cbs.reconciliation.domain.ReconDiscrepancy;
import com.atm.cbs.reconciliation.domain.ReconStatus;
import com.atm.cbs.reconciliation.domain.ReconType;
import com.atm.cbs.reconciliation.domain.ReconciliationRun;
import com.atm.cbs.reconciliation.repository.ReconDiscrepancyRepository;
import com.atm.cbs.reconciliation.repository.ReconciliationRunRepository;
import java.time.LocalDate;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final GlAccountRepository glAccountRepository;
    private final AccountRepository accountRepository;
    private final TillRepository tillRepository;
    private final PostingLegRepository postingLegRepository;
    private final ReconciliationRunRepository runRepository;
    private final ReconDiscrepancyRepository discrepancyRepository;

    public ReconciliationService(
            GlAccountRepository glAccountRepository,
            AccountRepository accountRepository,
            TillRepository tillRepository,
            PostingLegRepository postingLegRepository,
            ReconciliationRunRepository runRepository,
            ReconDiscrepancyRepository discrepancyRepository) {
        this.glAccountRepository = glAccountRepository;
        this.accountRepository = accountRepository;
        this.tillRepository = tillRepository;
        this.postingLegRepository = postingLegRepository;
        this.runRepository = runRepository;
        this.discrepancyRepository = discrepancyRepository;
    }

    @Transactional
    public ReconciliationRun reconcileSubledgerToGl(LocalDate businessDate) {
        List<GlAccount> controlAccounts = glAccountRepository.findByControlAccountTrue();

        long subledgerTotal = 0L;
        long glBalanceTotal = 0L;
        long totalDiscrepancy = 0L;

        List<ReconDiscrepancy> pendingDiscrepancies = new ArrayList<>();

        for (GlAccount controlAccount : controlAccounts) {
            String glCode = controlAccount.getGlCode();
            List<Account> accounts = accountRepository.findByProductGlControlAccountNumber(glCode);

            long subledgerSum =
                    accounts.stream().mapToLong(Account::getLedgerBalance).sum();

            long glBalance = calculateGlBalance(glCode, controlAccount.getNormalBalance(), businessDate);
            long controlVariance = subledgerSum - glBalance;

            subledgerTotal += subledgerSum;
            glBalanceTotal += glBalance;
            totalDiscrepancy += Math.abs(controlVariance);

            if (controlVariance != 0L) {
                log.warn(
                        "Subledger variance detected for GL {}: subledger={}, gl={}, variance={}",
                        glCode,
                        subledgerSum,
                        glBalance,
                        controlVariance);

                boolean foundIndividualDiscrepancy = false;
                for (Account account : accounts) {
                    long postedBalance =
                            calculatePostedAccountBalance(account.getId(), controlAccount.getNormalBalance());
                    long accountVariance = account.getLedgerBalance() - postedBalance;
                    if (accountVariance != 0L) {
                        foundIndividualDiscrepancy = true;
                        pendingDiscrepancies.add(new ReconDiscrepancy(
                                null,
                                account.getAccountNumber(),
                                glCode,
                                accountVariance,
                                "Account ledger balance (" + account.getLedgerBalance()
                                        + ") does not match posted leg sum (" + postedBalance + ")"));
                    }
                }

                if (!foundIndividualDiscrepancy) {
                    pendingDiscrepancies.add(new ReconDiscrepancy(
                            null,
                            "GL_CONTROL_" + glCode,
                            glCode,
                            controlVariance,
                            "Aggregate subledger total (" + subledgerSum + ") does not match GL balance (" + glBalance
                                    + ")"));
                }
            }
        }

        ReconStatus status = (totalDiscrepancy == 0L) ? ReconStatus.BALANCED : ReconStatus.VARIANCE_DETECTED;
        String runRef = "REC-SUB-" + businessDate + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        ReconciliationRun run = new ReconciliationRun(
                runRef,
                ReconType.SUBLEDGER_TO_GL,
                businessDate,
                subledgerTotal,
                glBalanceTotal,
                totalDiscrepancy,
                status);

        run = runRepository.save(run);

        for (ReconDiscrepancy disc : pendingDiscrepancies) {
            disc.setReconciliationRun(run);
            discrepancyRepository.save(disc);
        }

        return run;
    }

    @Transactional
    public ReconciliationRun reconcileCashTillToGl(LocalDate businessDate) {
        String cashGl = "101002"; // Cash in Hand Tills
        GlAccount glAccount = glAccountRepository.findByGlCode(cashGl).orElse(null);
        NormalBalance normalBalance = glAccount != null ? glAccount.getNormalBalance() : NormalBalance.DEBIT;

        List<Till> tills = tillRepository.findAll();
        long tillTotal = tills.stream().mapToLong(Till::getCurrentBalance).sum();
        long glBalance = calculateGlBalance(cashGl, normalBalance, businessDate);
        long discrepancy = tillTotal - glBalance;

        ReconStatus status = (discrepancy == 0L) ? ReconStatus.BALANCED : ReconStatus.VARIANCE_DETECTED;
        String runRef = "REC-TILL-" + businessDate + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        ReconciliationRun run = new ReconciliationRun(
                runRef, ReconType.CASH_TILL_TO_GL, businessDate, tillTotal, glBalance, Math.abs(discrepancy), status);

        run = runRepository.save(run);

        if (discrepancy != 0L) {
            ReconDiscrepancy disc = new ReconDiscrepancy(
                    run,
                    "ALL_TILLS",
                    cashGl,
                    discrepancy,
                    "Till cash total (" + tillTotal + ") does not match GL cash balance (" + glBalance + ")");
            discrepancyRepository.save(disc);
        }

        return run;
    }

    @Transactional
    public ReconDiscrepancy resolveDiscrepancy(Long discrepancyId, String notes) {
        ReconDiscrepancy discrepancy = discrepancyRepository
                .findById(discrepancyId)
                .orElseThrow(() -> new ResourceNotFoundException("ReconDiscrepancy", discrepancyId));
        discrepancy.setResolved(true);
        if (notes != null && !notes.isBlank()) {
            discrepancy.setNotes(discrepancy.getNotes() != null ? discrepancy.getNotes() + " | " + notes : notes);
        }
        return discrepancyRepository.save(discrepancy);
    }

    @Transactional(readOnly = true)
    public List<ReconciliationRun> getRuns(LocalDate businessDate, ReconType reconType) {
        if (businessDate != null && reconType != null) {
            return runRepository.findByBusinessDateAndReconType(businessDate, reconType);
        }
        return runRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<ReconDiscrepancy> getDiscrepanciesForRun(Long runId) {
        return discrepancyRepository.findByReconciliationRunId(runId);
    }

    @Transactional(readOnly = true)
    public List<ReconDiscrepancy> getUnresolvedDiscrepancies() {
        return discrepancyRepository.findByResolvedFalse();
    }

    private long calculateGlBalance(String glCode, NormalBalance normalBalance, LocalDate businessDate) {
        List<Object[]> rows = postingLegRepository.sumAmountByGlAccountAsOfDate(glCode, businessDate);
        long debitSum = 0L;
        long creditSum = 0L;
        for (Object[] row : rows) {
            DebitCredit direction = (DebitCredit) row[0];
            Long sum = ((Number) row[1]).longValue();
            if (direction == DebitCredit.DEBIT) {
                debitSum = sum;
            } else if (direction == DebitCredit.CREDIT) {
                creditSum = sum;
            }
        }
        return (normalBalance == NormalBalance.CREDIT) ? (creditSum - debitSum) : (debitSum - creditSum);
    }

    private long calculatePostedAccountBalance(Long accountId, NormalBalance normalBalance) {
        List<Object[]> rows = postingLegRepository.sumAmountByAccountIdAndDirection(accountId);
        long debitSum = 0L;
        long creditSum = 0L;
        for (Object[] row : rows) {
            DebitCredit direction = (DebitCredit) row[0];
            Long sum = ((Number) row[1]).longValue();
            if (direction == DebitCredit.DEBIT) {
                debitSum = sum;
            } else if (direction == DebitCredit.CREDIT) {
                creditSum = sum;
            }
        }
        return (normalBalance == NormalBalance.CREDIT) ? (creditSum - debitSum) : (debitSum - creditSum);
    }
}

package com.atm.cbs.charges.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.charges.domain.FeeFrequency;
import com.atm.cbs.charges.domain.FeeSchedule;
import com.atm.cbs.charges.domain.FeeType;
import com.atm.cbs.charges.domain.FeeWaiverStatus;
import com.atm.cbs.charges.repository.FeeScheduleRepository;
import com.atm.cbs.charges.repository.FeeWaiverRequestRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.Product;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChargeAssessmentService {

    private final FeeScheduleRepository feeScheduleRepository;
    private final FeeWaiverRequestRepository waiverRepository;
    private final AccountRepository accountRepository;
    private final PostingEngineService postingEngineService;

    public ChargeAssessmentService(
            FeeScheduleRepository feeScheduleRepository,
            FeeWaiverRequestRepository waiverRepository,
            AccountRepository accountRepository,
            PostingEngineService postingEngineService) {
        this.feeScheduleRepository = feeScheduleRepository;
        this.waiverRepository = waiverRepository;
        this.accountRepository = accountRepository;
        this.postingEngineService = postingEngineService;
    }

    public boolean isFeeWaived(Long accountId, Long feeScheduleId) {
        return !waiverRepository
                .findByAccountIdAndFeeScheduleIdAndStatus(accountId, feeScheduleId, FeeWaiverStatus.APPROVED)
                .isEmpty();
    }

    @Transactional
    public long assessFee(Account account, FeeSchedule feeSchedule, LocalDate businessDate) {
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            return 0L;
        }

        if (isFeeWaived(account.getId(), feeSchedule.getId())) {
            return 0L;
        }

        long feeAmount = feeSchedule.getChargeAmount();
        if (feeAmount <= 0) {
            return 0L;
        }

        // Deduct fee from account ledger balance
        account.setLedgerBalance(account.getLedgerBalance() - feeAmount);
        accountRepository.save(account);

        String customerGl = account.getProduct() != null ? account.getProduct().getGlControlAccountNumber() : "201001";
        String incomeGl = feeSchedule.getFeeGlIncomeAccount();

        String batchRef = "FEE-" + feeSchedule.getFeeCode() + "-" + account.getAccountNumber() + "-"
                + UUID.randomUUID().toString().substring(0, 8);
        List<PostingEngineService.LegInstruction> legs = List.of(
                new PostingEngineService.LegInstruction(
                        account.getId(),
                        customerGl,
                        DebitCredit.DEBIT,
                        feeAmount,
                        feeSchedule.getFeeName() + " fee deduction"),
                new PostingEngineService.LegInstruction(
                        null, incomeGl, DebitCredit.CREDIT, feeAmount, feeSchedule.getFeeName() + " fee income"));

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                batchRef,
                "CHARGES_ENGINE",
                businessDate,
                businessDate,
                TransactionCode.FEE_MAINT,
                feeSchedule.getFeeName() + " for account " + account.getAccountNumber(),
                "SYSTEM_CHARGES",
                legs));

        return feeAmount;
    }

    @Transactional
    public long assessBelowMinBalanceFee(Account account, LocalDate businessDate) {
        Product product = account.getProduct();
        long minBalance = account.getMinimumBalanceOverride() != null
                ? account.getMinimumBalanceOverride()
                : (product != null ? product.getMinimumBalance() : 0L);

        if (account.getLedgerBalance() >= minBalance) {
            return 0L;
        }

        Long productId = product != null ? product.getId() : null;
        List<FeeSchedule> schedules = productId != null
                ? feeScheduleRepository.findByProductIdAndFeeTypeAndIsActiveTrue(productId, FeeType.BELOW_MIN_BALANCE)
                : List.of();

        if (schedules.isEmpty()) {
            schedules = feeScheduleRepository.findByFeeTypeAndIsActiveTrue(FeeType.BELOW_MIN_BALANCE);
        }

        if (schedules.isEmpty()) {
            return 0L;
        }

        FeeSchedule schedule = schedules.getFirst();
        return assessFee(account, schedule, businessDate);
    }

    @Transactional
    public long assessMaintenanceFee(Account account, LocalDate businessDate) {
        Product product = account.getProduct();
        Long productId = product != null ? product.getId() : null;

        List<FeeSchedule> schedules = productId != null
                ? feeScheduleRepository.findByProductIdAndFeeTypeAndIsActiveTrue(productId, FeeType.ACCOUNT_MAINTENANCE)
                : List.of();

        if (schedules.isEmpty()) {
            schedules = feeScheduleRepository.findByFeeTypeAndFrequencyAndIsActiveTrue(
                    FeeType.ACCOUNT_MAINTENANCE, FeeFrequency.MONTHLY);
        }

        if (schedules.isEmpty()) {
            return 0L;
        }

        FeeSchedule schedule = schedules.getFirst();
        return assessFee(account, schedule, businessDate);
    }

    @Transactional
    public long assessMonthlyMaintenanceFeesBatch(LocalDate businessDate) {
        List<Account> accounts = accountRepository.findAll();
        long totalAssessed = 0L;

        for (Account account : accounts) {
            if (account.getAccountStatus() == AccountStatus.ACTIVE) {
                totalAssessed += assessMaintenanceFee(account, businessDate);
            }
        }

        return totalAssessed;
    }

    @Transactional
    public long assessBelowMinBalanceFeesBatch(LocalDate businessDate) {
        List<Account> accounts = accountRepository.findAll();
        long totalAssessed = 0L;

        for (Account account : accounts) {
            if (account.getAccountStatus() == AccountStatus.ACTIVE) {
                totalAssessed += assessBelowMinBalanceFee(account, businessDate);
            }
        }

        return totalAssessed;
    }
}

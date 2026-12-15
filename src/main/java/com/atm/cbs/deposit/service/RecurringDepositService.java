package com.atm.cbs.deposit.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.deposit.domain.InstalmentStatus;
import com.atm.cbs.deposit.domain.RdInstalmentSchedule;
import com.atm.cbs.deposit.domain.RecurringDeposit;
import com.atm.cbs.deposit.repository.RdInstalmentScheduleRepository;
import com.atm.cbs.deposit.repository.RecurringDepositRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecurringDepositService {

    private final RecurringDepositRepository rdRepository;
    private final RdInstalmentScheduleRepository scheduleRepository;
    private final AccountRepository accountRepository;
    private final PostingEngineService postingEngineService;

    public RecurringDepositService(
            RecurringDepositRepository rdRepository,
            RdInstalmentScheduleRepository scheduleRepository,
            AccountRepository accountRepository,
            PostingEngineService postingEngineService) {
        this.rdRepository = rdRepository;
        this.scheduleRepository = scheduleRepository;
        this.accountRepository = accountRepository;
        this.postingEngineService = postingEngineService;
    }

    @Transactional
    public RecurringDeposit bookRecurringDeposit(
            Long rdAccountId,
            Long fundingAccountId,
            Long monthlyInstalmentAmount,
            int tenureMonths,
            BigDecimal annualInterestRate,
            int instalmentDayOfMonth,
            LocalDate bookingDate) {
        Account rdAccount = accountRepository
                .findById(rdAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", rdAccountId));
        Account fundingAccount = accountRepository
                .findById(fundingAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", fundingAccountId));

        Long firstLock = Math.min(rdAccountId, fundingAccountId);
        Long secondLock = Math.max(rdAccountId, fundingAccountId);

        Account firstLocked = accountRepository.findWithLockById(firstLock).orElseThrow();
        Account secondLocked = accountRepository.findWithLockById(secondLock).orElseThrow();

        Account lockedFunding = fundingAccountId.equals(firstLock) ? firstLocked : secondLocked;
        Account lockedRd = rdAccountId.equals(firstLock) ? firstLocked : secondLocked;

        if (lockedFunding.getLedgerBalance() < monthlyInstalmentAmount) {
            throw new InsufficientFundsException(
                    lockedFunding.getAccountNumber(), lockedFunding.getLedgerBalance(), monthlyInstalmentAmount);
        }

        LocalDate maturityDate = bookingDate.plusMonths(tenureMonths);
        long expectedMaturityAmount = monthlyInstalmentAmount * tenureMonths; // Simple baseline

        RecurringDeposit rd = new RecurringDeposit(
                lockedRd,
                monthlyInstalmentAmount,
                tenureMonths,
                annualInterestRate,
                instalmentDayOfMonth,
                bookingDate,
                maturityDate,
                lockedFunding,
                expectedMaturityAmount);
        rd.setTotalInstalmentsPaid(1);
        RecurringDeposit savedRd = rdRepository.save(rd);

        // Deduct 1st instalment
        lockedFunding.setLedgerBalance(lockedFunding.getLedgerBalance() - monthlyInstalmentAmount);
        lockedRd.setLedgerBalance(lockedRd.getLedgerBalance() + monthlyInstalmentAmount);
        lockedFunding.setLastTransactionDate(bookingDate);
        lockedRd.setLastTransactionDate(bookingDate);

        List<RdInstalmentSchedule> schedules = new ArrayList<>();
        for (int i = 1; i <= tenureMonths; i++) {
            LocalDate dueDate;
            if (i == 1) {
                dueDate = bookingDate;
            } else {
                LocalDate targetMonth = bookingDate.plusMonths(i - 1);
                int validDay = Math.min(instalmentDayOfMonth, targetMonth.lengthOfMonth());
                dueDate = targetMonth.withDayOfMonth(validDay);
            }

            RdInstalmentSchedule schedule = new RdInstalmentSchedule(savedRd, i, dueDate, monthlyInstalmentAmount);
            if (i == 1) {
                schedule.setStatus(InstalmentStatus.PAID);
                schedule.setAmountPaid(monthlyInstalmentAmount);
                schedule.setPaidDate(bookingDate);
            }
            schedules.add(schedule);
        }

        scheduleRepository.saveAll(schedules);

        var leg1 = new PostingEngineService.LegInstruction(
                lockedFunding.getId(),
                lockedFunding.getProduct().getGlControlAccountNumber(),
                DebitCredit.DEBIT,
                monthlyInstalmentAmount,
                "RD 1st Instalment Debit");
        var leg2 = new PostingEngineService.LegInstruction(
                lockedRd.getId(),
                lockedRd.getProduct().getGlControlAccountNumber(),
                DebitCredit.CREDIT,
                monthlyInstalmentAmount,
                "RD 1st Instalment Credit");

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-RD-BOOKING",
                "DEPOSIT_ENGINE",
                bookingDate,
                bookingDate,
                TransactionCode.TRF_INT,
                "RD Booking 1st Instalment",
                "system",
                List.of(leg1, leg2)));

        accountRepository.save(lockedFunding);
        accountRepository.save(lockedRd);

        return savedRd;
    }

    @Transactional
    public void payInstalment(Long rdId, int instalmentNumber, LocalDate paidDate) {
        RecurringDeposit rd =
                rdRepository.findById(rdId).orElseThrow(() -> new ResourceNotFoundException("RecurringDeposit", rdId));

        RdInstalmentSchedule schedule = scheduleRepository
                .findByRecurringDepositIdAndInstalmentNumber(rdId, instalmentNumber)
                .orElseThrow(() -> new ResourceNotFoundException("RdInstalmentSchedule", instalmentNumber));

        Long fundingId = rd.getFundingAccount().getId();
        Long rdAccountId = rd.getAccount().getId();

        Long firstLock = Math.min(rdAccountId, fundingId);
        Long secondLock = Math.max(rdAccountId, fundingId);

        Account firstLocked = accountRepository.findWithLockById(firstLock).orElseThrow();
        Account secondLocked = accountRepository.findWithLockById(secondLock).orElseThrow();

        Account fundingAccount = fundingId.equals(firstLock) ? firstLocked : secondLocked;
        Account rdAccount = rdAccountId.equals(firstLock) ? firstLocked : secondLocked;

        long amount = schedule.getAmountDue();
        if (fundingAccount.getLedgerBalance() < amount) {
            schedule.setStatus(InstalmentStatus.OVERDUE);
            rd.setMissedInstalmentsCount(rd.getMissedInstalmentsCount() + 1);
            scheduleRepository.save(schedule);
            rdRepository.save(rd);
            throw new InsufficientFundsException(
                    fundingAccount.getAccountNumber(), fundingAccount.getLedgerBalance(), amount);
        }

        fundingAccount.setLedgerBalance(fundingAccount.getLedgerBalance() - amount);
        rdAccount.setLedgerBalance(rdAccount.getLedgerBalance() + amount);
        fundingAccount.setLastTransactionDate(paidDate);
        rdAccount.setLastTransactionDate(paidDate);

        schedule.setStatus(InstalmentStatus.PAID);
        schedule.setAmountPaid(amount);
        schedule.setPaidDate(paidDate);
        rd.setTotalInstalmentsPaid(rd.getTotalInstalmentsPaid() + 1);

        var leg1 = new PostingEngineService.LegInstruction(
                fundingAccount.getId(),
                fundingAccount.getProduct().getGlControlAccountNumber(),
                DebitCredit.DEBIT,
                amount,
                "RD Monthly Instalment #" + instalmentNumber + " DR");
        var leg2 = new PostingEngineService.LegInstruction(
                rdAccount.getId(),
                rdAccount.getProduct().getGlControlAccountNumber(),
                DebitCredit.CREDIT,
                amount,
                "RD Monthly Instalment #" + instalmentNumber + " CR");

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-RD-INSTALMENT",
                "DEPOSIT_ENGINE",
                paidDate,
                paidDate,
                TransactionCode.TRF_INT,
                "RD Monthly Instalment " + instalmentNumber,
                "system",
                List.of(leg1, leg2)));

        scheduleRepository.save(schedule);
        rdRepository.save(rd);
        accountRepository.save(fundingAccount);
        accountRepository.save(rdAccount);
    }
}

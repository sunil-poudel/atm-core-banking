package com.atm.cbs.deposit.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.exception.InvalidDepositStateException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.deposit.domain.DepositStatus;
import com.atm.cbs.deposit.domain.FixedDeposit;
import com.atm.cbs.deposit.domain.MaturityInstruction;
import com.atm.cbs.deposit.repository.FixedDepositRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FixedDepositService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal DAYS_IN_YEAR = new BigDecimal("365");

    private final FixedDepositRepository fdRepository;
    private final AccountRepository accountRepository;
    private final PostingEngineService postingEngineService;

    public FixedDepositService(
            FixedDepositRepository fdRepository,
            AccountRepository accountRepository,
            PostingEngineService postingEngineService) {
        this.fdRepository = fdRepository;
        this.accountRepository = accountRepository;
        this.postingEngineService = postingEngineService;
    }

    @Transactional
    public FixedDeposit bookFixedDeposit(
            Long fdAccountId,
            Long fundingAccountId,
            Long principalAmount,
            int tenureMonths,
            int tenureDays,
            BigDecimal annualInterestRate,
            MaturityInstruction maturityInstruction,
            Long payoutAccountId,
            LocalDate bookingDate) {
        Account fdAccount = accountRepository
                .findById(fdAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", fdAccountId));

        Long firstLock = Math.min(fdAccountId, fundingAccountId);
        Long secondLock = Math.max(fdAccountId, fundingAccountId);

        Account firstLocked = accountRepository.findWithLockById(firstLock).orElseThrow();
        Account secondLocked = accountRepository.findWithLockById(secondLock).orElseThrow();

        Account fundingAccount = fundingAccountId.equals(firstLock) ? firstLocked : secondLocked;

        if (fundingAccount.getLedgerBalance() < principalAmount) {
            throw new InsufficientFundsException(
                    fundingAccount.getAccountNumber(), fundingAccount.getLedgerBalance(), principalAmount);
        }

        LocalDate maturityDate = bookingDate.plusMonths(tenureMonths).plusDays(tenureDays);

        // Simple interest: I = P * r * (days / 365)
        long totalDays = ChronoUnit.DAYS.between(bookingDate, maturityDate);
        BigDecimal p = BigDecimal.valueOf(principalAmount);
        BigDecimal r = annualInterestRate.divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP);
        BigDecimal t = BigDecimal.valueOf(totalDays).divide(DAYS_IN_YEAR, 8, RoundingMode.HALF_UP);
        BigDecimal expectedInterest = p.multiply(r).multiply(t);
        long expectedMaturityAmount = principalAmount
                + expectedInterest.setScale(0, RoundingMode.HALF_UP).longValue();

        fundingAccount.setLedgerBalance(fundingAccount.getLedgerBalance() - principalAmount);
        fdAccount.setLedgerBalance(fdAccount.getLedgerBalance() + principalAmount);
        fundingAccount.setLastTransactionDate(bookingDate);
        fdAccount.setLastTransactionDate(bookingDate);

        Account payoutAccount = payoutAccountId != null
                ? accountRepository.findById(payoutAccountId).orElse(null)
                : null;

        FixedDeposit fd = new FixedDeposit(
                fdAccount,
                principalAmount,
                tenureMonths,
                tenureDays,
                annualInterestRate,
                bookingDate,
                maturityDate,
                maturityInstruction,
                payoutAccount,
                expectedMaturityAmount,
                new BigDecimal("1.00"));

        var leg1 = new PostingEngineService.LegInstruction(
                fundingAccount.getId(),
                fundingAccount.getProduct().getGlControlAccountNumber(),
                DebitCredit.DEBIT,
                principalAmount,
                "FD Booking Funding Debit");
        var leg2 = new PostingEngineService.LegInstruction(
                fdAccount.getId(),
                fdAccount.getProduct().getGlControlAccountNumber(),
                DebitCredit.CREDIT,
                principalAmount,
                "FD Principal Booking Credit");

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-FD-BOOKING",
                "DEPOSIT_ENGINE",
                bookingDate,
                bookingDate,
                TransactionCode.TRF_INT,
                "Fixed Deposit Booking",
                "system",
                List.of(leg1, leg2)));

        accountRepository.save(fundingAccount);
        accountRepository.save(fdAccount);

        return fdRepository.save(fd);
    }

    @Transactional
    public FixedDeposit liquidatePremature(Long fdId, LocalDate liquidationDate, String reason) {
        FixedDeposit fd =
                fdRepository.findById(fdId).orElseThrow(() -> new ResourceNotFoundException("FixedDeposit", fdId));

        if (fd.getDepositStatus() != DepositStatus.ACTIVE) {
            throw new InvalidDepositStateException("Fixed deposit " + fdId + " is not in ACTIVE status");
        }

        BigDecimal penaltyRate = fd.getAnnualInterestRate().subtract(fd.getPrematurePenaltyRatePercentage());
        if (penaltyRate.compareTo(BigDecimal.ZERO) < 0) {
            penaltyRate = BigDecimal.ZERO;
        }

        long daysElapsed = Math.max(1, ChronoUnit.DAYS.between(fd.getBookingDate(), liquidationDate));
        BigDecimal p = BigDecimal.valueOf(fd.getPrincipalAmount());
        BigDecimal r = penaltyRate.divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP);
        BigDecimal t = BigDecimal.valueOf(daysElapsed).divide(DAYS_IN_YEAR, 8, RoundingMode.HALF_UP);
        long earnedInterest =
                p.multiply(r).multiply(t).setScale(0, RoundingMode.HALF_UP).longValue();

        long totalPayout = fd.getPrincipalAmount() + earnedInterest;

        Account fdAccount =
                accountRepository.findWithLockById(fd.getAccount().getId()).orElseThrow();
        Account payoutAccount = accountRepository
                .findWithLockById(fd.getMaturityPayoutAccount().getId())
                .orElseThrow();

        fdAccount.setLedgerBalance(0L);
        payoutAccount.setLedgerBalance(payoutAccount.getLedgerBalance() + totalPayout);
        fdAccount.setLastTransactionDate(liquidationDate);
        payoutAccount.setLastTransactionDate(liquidationDate);

        var leg1 = new PostingEngineService.LegInstruction(
                fdAccount.getId(),
                fdAccount.getProduct().getGlControlAccountNumber(),
                DebitCredit.DEBIT,
                fd.getPrincipalAmount(),
                "FD Premature Liquidation Principal DR");
        var leg2 = new PostingEngineService.LegInstruction(
                payoutAccount.getId(),
                payoutAccount.getProduct().getGlControlAccountNumber(),
                DebitCredit.CREDIT,
                fd.getPrincipalAmount(),
                "FD Premature Liquidation Principal CR");

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-FD-LIQUIDATION",
                "DEPOSIT_ENGINE",
                liquidationDate,
                liquidationDate,
                TransactionCode.TRF_INT,
                "FD Premature Liquidation: " + reason,
                "system",
                List.of(leg1, leg2)));

        fd.setDepositStatus(DepositStatus.LIQUIDATED_PREMATURE);
        fd.setClosedDate(liquidationDate);

        accountRepository.save(fdAccount);
        accountRepository.save(payoutAccount);

        return fdRepository.save(fd);
    }
}

package com.atm.cbs.teller.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.*;
import com.atm.cbs.common.time.BusinessDateProvider;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TellerTransactionService {

    private final TillRepository tillRepository;
    private final AccountRepository accountRepository;
    private final PostingEngineService postingEngineService;
    private final BusinessDateProvider businessDateProvider;

    public record TellerTransactionResult(String journalReference, Long transactionId, Long balanceAfter) {}

    public TellerTransactionService(
            TillRepository tillRepository,
            AccountRepository accountRepository,
            PostingEngineService postingEngineService,
            BusinessDateProvider businessDateProvider) {
        this.tillRepository = tillRepository;
        this.accountRepository = accountRepository;
        this.postingEngineService = postingEngineService;
        this.businessDateProvider = businessDateProvider;
    }

    @Transactional
    public TellerTransactionResult cashDeposit(
            Long tillId, Long accountId, Long amount, String narrative, String tellerUsername) {
        Till till = tillRepository.findById(tillId).orElseThrow(() -> new ResourceNotFoundException("Till", tillId));

        if (!till.isOpen()) {
            throw new TillNotOpenException(till.getTillCode());
        }

        Account account = accountRepository
                .findWithLockById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        if (account.getAccountStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException(account.getAccountNumber());
        }
        if (account.getAccountStatus() == AccountStatus.CLOSED) {
            throw new AccountNotActiveException(
                    account.getAccountNumber(), account.getAccountStatus().name());
        }

        till.credit(amount);
        account.setLedgerBalance(account.getLedgerBalance() + amount);
        LocalDate bDate = businessDateProvider.getBusinessDate();
        account.setLastTransactionDate(bDate);

        var leg1 = new PostingEngineService.LegInstruction(
                null, till.getGlAccountNumber(), DebitCredit.DEBIT, amount, "Cash deposit till " + till.getTillCode());
        var leg2 = new PostingEngineService.LegInstruction(
                account.getId(),
                account.getProduct().getGlControlAccountNumber(),
                DebitCredit.CREDIT,
                amount,
                narrative != null ? narrative : "Cash deposit");

        JournalEntry entry = postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-TELLER-" + till.getTillCode(),
                "TELLER",
                bDate,
                bDate,
                TransactionCode.CASH_DEP,
                narrative != null ? narrative : "Counter Cash Deposit",
                tellerUsername,
                List.of(leg1, leg2)));

        tillRepository.save(till);
        accountRepository.save(account);

        return new TellerTransactionResult(entry.getEntryReference(), entry.getId(), account.getLedgerBalance());
    }

    @Transactional
    public TellerTransactionResult cashWithdrawal(
            Long tillId, Long accountId, Long amount, String narrative, String tellerUsername) {
        Till till = tillRepository.findById(tillId).orElseThrow(() -> new ResourceNotFoundException("Till", tillId));

        if (!till.isOpen()) {
            throw new TillNotOpenException(till.getTillCode());
        }

        Account account = accountRepository
                .findWithLockById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        if (account.getAccountStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException(account.getAccountNumber());
        }
        if (account.getAccountStatus() == AccountStatus.POST_NO_DEBIT) {
            throw new PostNoDebitException(account.getAccountNumber());
        }
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(
                    account.getAccountNumber(), account.getAccountStatus().name());
        }

        long available = account.getLedgerBalance() + account.getOverdraftLimit();
        if (available < amount) {
            throw new InsufficientFundsException(account.getAccountNumber(), available, amount);
        }

        till.debit(amount);
        account.setLedgerBalance(account.getLedgerBalance() - amount);
        LocalDate bDate = businessDateProvider.getBusinessDate();
        account.setLastTransactionDate(bDate);

        var leg1 = new PostingEngineService.LegInstruction(
                account.getId(),
                account.getProduct().getGlControlAccountNumber(),
                DebitCredit.DEBIT,
                amount,
                narrative != null ? narrative : "Cash withdrawal");
        var leg2 = new PostingEngineService.LegInstruction(
                null,
                till.getGlAccountNumber(),
                DebitCredit.CREDIT,
                amount,
                "Cash withdrawal till " + till.getTillCode());

        JournalEntry entry = postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-TELLER-" + till.getTillCode(),
                "TELLER",
                bDate,
                bDate,
                TransactionCode.CASH_WDL,
                narrative != null ? narrative : "Counter Cash Withdrawal",
                tellerUsername,
                List.of(leg1, leg2)));

        tillRepository.save(till);
        accountRepository.save(account);

        return new TellerTransactionResult(entry.getEntryReference(), entry.getId(), account.getLedgerBalance());
    }
}

package com.atm.cbs.transfer.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.*;
import com.atm.cbs.common.time.BusinessDateProvider;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final PostingEngineService postingEngineService;
    private final HoldManagementService holdManagementService;
    private final LimitService limitService;
    private final BusinessDateProvider businessDateProvider;

    public record TransferResult(
            String journalReference, Long transactionId, Long sourceBalanceAfter, Long destBalanceAfter) {}

    public TransferService(
            AccountRepository accountRepository,
            PostingEngineService postingEngineService,
            HoldManagementService holdManagementService,
            LimitService limitService,
            BusinessDateProvider businessDateProvider) {
        this.accountRepository = accountRepository;
        this.postingEngineService = postingEngineService;
        this.holdManagementService = holdManagementService;
        this.limitService = limitService;
        this.businessDateProvider = businessDateProvider;
    }

    @Transactional
    public TransferResult internalTransfer(
            Long sourceAccountId,
            Long destinationAccountId,
            Long amount,
            String narrative,
            String channel,
            String initiatedByUser) {
        if (sourceAccountId.equals(destinationAccountId)) {
            throw new SameAccountTransferException();
        }

        // Strict deterministic ascending lock ordering min(id1, id2) -> max(id1, id2) to prevent deadlocks
        Long firstLockId = Math.min(sourceAccountId, destinationAccountId);
        Long secondLockId = Math.max(sourceAccountId, destinationAccountId);

        Account firstLocked = accountRepository
                .findWithLockById(firstLockId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", firstLockId));
        Account secondLocked = accountRepository
                .findWithLockById(secondLockId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", secondLockId));

        Account source = sourceAccountId.equals(firstLockId) ? firstLocked : secondLocked;
        Account dest = destinationAccountId.equals(firstLockId) ? firstLocked : secondLocked;

        // Check channel limits
        if (source.getProduct() != null) {
            limitService.validateLimit(source.getProduct().getId(), channel, amount, 0L);
        }

        // Status checks
        if (source.getAccountStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException(source.getAccountNumber());
        }
        if (source.getAccountStatus() == AccountStatus.POST_NO_DEBIT) {
            throw new PostNoDebitException(source.getAccountNumber());
        }
        if (source.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(
                    source.getAccountNumber(), source.getAccountStatus().name());
        }

        if (dest.getAccountStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException(dest.getAccountNumber());
        }
        if (dest.getAccountStatus() == AccountStatus.CLOSED) {
            throw new AccountNotActiveException(
                    dest.getAccountNumber(), dest.getAccountStatus().name());
        }

        // Check available funds considering active holds and liens
        long activeHolds = holdManagementService.getActiveHoldsTotal(sourceAccountId);
        long activeLiens = holdManagementService.getActiveLiensTotal(sourceAccountId);
        long available = source.getLedgerBalance() + source.getOverdraftLimit() - activeHolds - activeLiens;

        if (available < amount) {
            throw new InsufficientFundsException(source.getAccountNumber(), available, amount);
        }

        source.setLedgerBalance(source.getLedgerBalance() - amount);
        dest.setLedgerBalance(dest.getLedgerBalance() + amount);

        LocalDate bDate = businessDateProvider.getBusinessDate();
        source.setLastTransactionDate(bDate);
        dest.setLastTransactionDate(bDate);

        String sourceGl = (source.getProduct() != null && source.getProduct().getGlControlAccountNumber() != null)
                ? source.getProduct().getGlControlAccountNumber()
                : "201001";
        String destGl = (dest.getProduct() != null && dest.getProduct().getGlControlAccountNumber() != null)
                ? dest.getProduct().getGlControlAccountNumber()
                : "201001";

        var leg1 = new PostingEngineService.LegInstruction(
                source.getId(),
                sourceGl,
                DebitCredit.DEBIT,
                amount,
                narrative != null ? narrative : "Internal transfer debit");
        var leg2 = new PostingEngineService.LegInstruction(
                dest.getId(),
                destGl,
                DebitCredit.CREDIT,
                amount,
                narrative != null ? narrative : "Internal transfer credit");

        JournalEntry entry = postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-TRF-" + channel,
                channel,
                bDate,
                bDate,
                TransactionCode.TRF_INT,
                narrative != null ? narrative : "Internal Account Transfer",
                initiatedByUser,
                List.of(leg1, leg2)));

        accountRepository.save(source);
        accountRepository.save(dest);

        return new TransferResult(
                entry.getEntryReference(), entry.getId(), source.getLedgerBalance(), dest.getLedgerBalance());
    }
}

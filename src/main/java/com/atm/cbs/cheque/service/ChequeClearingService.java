package com.atm.cbs.cheque.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.cheque.domain.ChequeLeaf;
import com.atm.cbs.cheque.domain.ChequeLeafStatus;
import com.atm.cbs.cheque.repository.ChequeLeafRepository;
import com.atm.cbs.common.exception.ChequeOperationException;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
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
public class ChequeClearingService {

    private final ChequeLeafRepository leafRepository;
    private final AccountRepository accountRepository;
    private final PostingEngineService postingEngineService;
    private final BusinessDateProvider businessDateProvider;

    public record ChequeClearingResult(String journalReference, Long transactionId, Long balanceAfter) {}

    public ChequeClearingService(
            ChequeLeafRepository leafRepository,
            AccountRepository accountRepository,
            PostingEngineService postingEngineService,
            BusinessDateProvider businessDateProvider) {
        this.leafRepository = leafRepository;
        this.accountRepository = accountRepository;
        this.postingEngineService = postingEngineService;
        this.businessDateProvider = businessDateProvider;
    }

    @Transactional
    public ChequeClearingResult clearInwardCheque(
            Long accountId, Long leafNumber, Long amount, LocalDate clearingDate) {
        ChequeLeaf leaf = leafRepository
                .findByAccountIdAndLeafNumber(accountId, leafNumber)
                .orElseThrow(() -> new ResourceNotFoundException("ChequeLeaf", leafNumber));

        if (leaf.getChequeStatus() == ChequeLeafStatus.STOPPED) {
            throw new ChequeOperationException(
                    "ERR_CHEQUE_STOPPED", "Payment stopped on cheque " + leafNumber + ": " + leaf.getStopReason());
        }

        Account account = accountRepository
                .findWithLockById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        long available = account.getLedgerBalance() + account.getOverdraftLimit();
        if (available < amount) {
            leaf.setChequeStatus(ChequeLeafStatus.BOUNCED);
            leafRepository.save(leaf);
            throw new InsufficientFundsException(account.getAccountNumber(), available, amount);
        }

        leaf.setChequeStatus(ChequeLeafStatus.CLEARED);
        leaf.setAmount(amount);
        leaf.setClearingDate(clearingDate);
        account.setLedgerBalance(account.getLedgerBalance() - amount);
        LocalDate bDate = businessDateProvider.getBusinessDate();
        account.setLastTransactionDate(bDate);

        String accountGl = (account.getProduct() != null && account.getProduct().getGlControlAccountNumber() != null)
                ? account.getProduct().getGlControlAccountNumber()
                : "201001";

        var leg1 = new PostingEngineService.LegInstruction(
                account.getId(), accountGl, DebitCredit.DEBIT, amount, "Inward cheque clearing leaf #" + leafNumber);
        var leg2 = new PostingEngineService.LegInstruction(
                null,
                "204001", // Inward clearing suspense
                DebitCredit.CREDIT,
                amount,
                "Clearing settlement cheque #" + leafNumber);

        JournalEntry entry = postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-CLEARING-INWARD",
                "CLEARING",
                bDate,
                clearingDate,
                TransactionCode.TRF_EXT_DR,
                "Inward Cheque Clearing Leaf " + leafNumber,
                "clearing.system",
                List.of(leg1, leg2)));

        leafRepository.save(leaf);
        accountRepository.save(account);

        return new ChequeClearingResult(entry.getEntryReference(), entry.getId(), account.getLedgerBalance());
    }
}

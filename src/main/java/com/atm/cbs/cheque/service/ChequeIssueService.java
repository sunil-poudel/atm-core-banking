package com.atm.cbs.cheque.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.cheque.domain.ChequeBook;
import com.atm.cbs.cheque.domain.ChequeLeaf;
import com.atm.cbs.cheque.repository.ChequeBookRepository;
import com.atm.cbs.cheque.repository.ChequeLeafRepository;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChequeIssueService {

    private final ChequeBookRepository bookRepository;
    private final ChequeLeafRepository leafRepository;
    private final AccountRepository accountRepository;

    public ChequeIssueService(
            ChequeBookRepository bookRepository,
            ChequeLeafRepository leafRepository,
            AccountRepository accountRepository) {
        this.bookRepository = bookRepository;
        this.leafRepository = leafRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public ChequeBook issueChequeBook(Long accountId, int leafCount, LocalDate issuedDate) {
        Account account = accountRepository
                .findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        long maxLeaf = leafRepository.findMaxLeafNumberByAccountId(accountId).orElse(0L);
        long startLeaf = maxLeaf + 1;
        long endLeaf = startLeaf + leafCount - 1;

        String bookNumber = "CB-" + account.getAccountNumber() + "-" + startLeaf;
        ChequeBook book = new ChequeBook(account, bookNumber, startLeaf, endLeaf, leafCount, issuedDate);
        ChequeBook savedBook = bookRepository.save(book);

        List<ChequeLeaf> leaves = new ArrayList<>(leafCount);
        for (long i = startLeaf; i <= endLeaf; i++) {
            leaves.add(new ChequeLeaf(savedBook, account, i));
        }

        leafRepository.saveAll(leaves);
        return savedBook;
    }
}

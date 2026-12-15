package com.atm.cbs.account.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.domain.OperatingMode;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.InvalidAccountStateException;
import com.atm.cbs.common.exception.NonZeroBalanceException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.product.domain.Product;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountLifecycleService {

    private final AccountRepository accountRepository;
    private final AccountNumberGenerator accountNumberGenerator;

    public AccountLifecycleService(AccountRepository accountRepository, AccountNumberGenerator accountNumberGenerator) {
        this.accountRepository = accountRepository;
        this.accountNumberGenerator = accountNumberGenerator;
    }

    @Transactional
    public Account openDraftAccount(
            Customer customer,
            Product product,
            Branch branch,
            String currency,
            OperatingMode operatingMode,
            Long minimumBalanceOverride,
            Long overdraftLimit) {
        Long seq = accountRepository.getNextAccountNumberSequence();
        String accountNumber = accountNumberGenerator.generate(
                branch.getBranchCode() != null ? branch.getBranchCode() : String.valueOf(branch.getId()),
                product.getProductCode() != null ? product.getProductCode() : "01",
                seq);

        Account account = new Account(
                accountNumber,
                customer,
                product,
                branch,
                currency != null ? currency : product.getCurrency(),
                AccountStatus.DRAFT,
                operatingMode != null ? operatingMode : OperatingMode.SINGLE,
                minimumBalanceOverride,
                overdraftLimit != null ? overdraftLimit : product.getMaxOverdraftLimit());

        return accountRepository.save(account);
    }

    @Transactional
    public Account submitForApproval(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getAccountStatus() != AccountStatus.DRAFT) {
            throw new InvalidAccountStateException("Only accounts in DRAFT status can be submitted for approval");
        }
        account.setAccountStatus(AccountStatus.PENDING_APPROVAL);
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    @Transactional
    public Account activateAccount(Long accountId, LocalDate openedDate) {
        Account account = getAccount(accountId);
        if (account.getAccountStatus() != AccountStatus.PENDING_APPROVAL
                && account.getAccountStatus() != AccountStatus.DRAFT) {
            throw new InvalidAccountStateException(
                    "Only accounts in PENDING_APPROVAL or DRAFT status can be activated");
        }
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setOpenedDate(openedDate);
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    @Transactional
    public Account markDormant(Long accountId, LocalDate dormantSince) {
        Account account = getAccount(accountId);
        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStateException("Only ACTIVE accounts can become dormant");
        }
        account.setAccountStatus(AccountStatus.DORMANT);
        account.setDormantSince(dormantSince);
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    @Transactional
    public Account reactivateDormantAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getAccountStatus() != AccountStatus.DORMANT) {
            throw new InvalidAccountStateException("Only DORMANT accounts can be reactivated");
        }
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setDormantSince(null);
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    @Transactional
    public Account freezeAccount(Long accountId) {
        Account account = getAccount(accountId);
        account.setAccountStatus(AccountStatus.FROZEN);
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    @Transactional
    public Account unfreezeAccount(Long accountId) {
        Account account = getAccount(accountId);
        if (account.getAccountStatus() != AccountStatus.FROZEN) {
            throw new InvalidAccountStateException("Only FROZEN accounts can be unfrozen");
        }
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    @Transactional
    public Account setPostNoDebit(Long accountId, boolean pnd) {
        Account account = getAccount(accountId);
        if (pnd) {
            account.setAccountStatus(AccountStatus.POST_NO_DEBIT);
        } else if (account.getAccountStatus() == AccountStatus.POST_NO_DEBIT) {
            account.setAccountStatus(AccountStatus.ACTIVE);
        }
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    @Transactional
    public Account closeAccount(Long accountId, LocalDate closedDate) {
        Account account = getAccount(accountId);
        if (account.getLedgerBalance() != 0L) {
            throw new NonZeroBalanceException(account.getAccountNumber(), account.getLedgerBalance());
        }
        account.setAccountStatus(AccountStatus.CLOSED);
        account.setClosedDate(closedDate);
        account.setUpdatedAt(Instant.now());
        return accountRepository.save(account);
    }

    public Account getAccount(Long id) {
        return accountRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Account", id));
    }

    public Account getAccountByNumber(String accountNumber) {
        return accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountNumber));
    }
}

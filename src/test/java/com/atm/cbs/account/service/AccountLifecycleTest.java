package com.atm.cbs.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.domain.OperatingMode;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.product.domain.Product;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountLifecycleTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountNumberGenerator accountNumberGenerator;

    private AccountLifecycleService accountLifecycleService;

    @BeforeEach
    void setUp() {
        accountLifecycleService = new AccountLifecycleService(accountRepository, accountNumberGenerator);
    }

    @Test
    @DisplayName("Should successfully transition account through Draft -> Pending -> Active")
    void testAccountLifecycleProgression() {
        Customer customer = new Customer();
        customer.setId(10L);

        Product product = new Product();
        product.setId(20L);
        product.setProductCode("SB-01");

        Branch branch = new Branch();
        branch.setId(101L);
        branch.setBranchCode("BR-101");

        when(accountNumberGenerator.generate(eq("BR-101"), eq("SB-01"), eq(100001L)))
                .thenReturn("101011000018");
        when(accountRepository.getNextAccountNumberSequence()).thenReturn(100001L);
        when(accountRepository.save(any(Account.class))).thenAnswer(i -> {
            Account acc = i.getArgument(0);
            if (acc.getId() == null) {
                acc.setId(500L);
            }
            return acc;
        });

        Account draft = accountLifecycleService.openDraftAccount(
                customer, product, branch, "USD", OperatingMode.SINGLE, null, 0L);

        assertThat(draft.getAccountStatus()).isEqualTo(AccountStatus.DRAFT);
        assertThat(draft.getAccountNumber()).isEqualTo("101011000018");

        when(accountRepository.findById(500L)).thenReturn(Optional.of(draft));

        Account pending = accountLifecycleService.submitForApproval(500L);
        assertThat(pending.getAccountStatus()).isEqualTo(AccountStatus.PENDING_APPROVAL);

        Account active = accountLifecycleService.activateAccount(500L, LocalDate.of(2026, 10, 24));
        assertThat(active.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(active.getOpenedDate()).isEqualTo(LocalDate.of(2026, 10, 24));
    }

    @Test
    @DisplayName("Should reject closing account when balance is non-zero")
    void testRejectCloseNonZeroBalance() {
        Account account = new Account();
        account.setId(500L);
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setLedgerBalance(15000L); // $150.00 remaining

        when(accountRepository.findById(500L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountLifecycleService.closeAccount(500L, LocalDate.of(2026, 10, 24)))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("balance must be zero");

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    @DisplayName("Should successfully close account when balance is zero")
    void testCloseZeroBalanceAccount() {
        Account account = new Account();
        account.setId(500L);
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setLedgerBalance(0L);

        when(accountRepository.findById(500L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

        Account closed = accountLifecycleService.closeAccount(500L, LocalDate.of(2026, 10, 24));
        assertThat(closed.getAccountStatus()).isEqualTo(AccountStatus.CLOSED);
        assertThat(closed.getClosedDate()).isEqualTo(LocalDate.of(2026, 10, 24));
    }

    @Test
    @DisplayName("Should manage freeze and post-no-debit states")
    void testFreezeAndPostNoDebit() {
        Account account = new Account();
        account.setId(500L);
        account.setAccountStatus(AccountStatus.ACTIVE);

        when(accountRepository.findById(500L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(i -> i.getArgument(0));

        Account frozen = accountLifecycleService.freezeAccount(500L);
        assertThat(frozen.getAccountStatus()).isEqualTo(AccountStatus.FROZEN);

        Account unfrozen = accountLifecycleService.unfreezeAccount(500L);
        assertThat(unfrozen.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);

        Account pnd = accountLifecycleService.setPostNoDebit(500L, true);
        assertThat(pnd.getAccountStatus()).isEqualTo(AccountStatus.POST_NO_DEBIT);

        Account activeAgain = accountLifecycleService.setPostNoDebit(500L, false);
        assertThat(activeAgain.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
    }
}

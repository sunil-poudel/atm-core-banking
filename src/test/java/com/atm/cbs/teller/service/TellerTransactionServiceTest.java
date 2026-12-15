package com.atm.cbs.teller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.exception.TillNotOpenException;
import com.atm.cbs.common.time.BusinessDateProvider;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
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
class TellerTransactionServiceTest {

    @Mock
    private TillRepository tillRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PostingEngineService postingEngineService;

    @Mock
    private BusinessDateProvider businessDateProvider;

    private TellerTransactionService tellerTransactionService;

    @BeforeEach
    void setUp() {
        tellerTransactionService = new TellerTransactionService(
                tillRepository, accountRepository, postingEngineService, businessDateProvider);
    }

    @Test
    @DisplayName("Should process cash deposit successfully into active account")
    void testCashDepositSuccess() {
        Till till = new Till(101L, "TILL-01", "USD");
        till.openTill(5L, 500000L); // Till open with $5,000 cash

        Product product = new Product();
        product.setGlControlAccountNumber("201001");

        Account account = new Account();
        account.setId(10L);
        account.setAccountNumber("101011000018");
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setProduct(product);
        account.setLedgerBalance(100000L); // $1,000 balance

        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(account));
        when(businessDateProvider.getBusinessDate()).thenReturn(LocalDate.of(2026, 10, 24));

        JournalEntry mockEntry = mock(JournalEntry.class);
        when(mockEntry.getEntryReference()).thenReturn("JE-DEP-001");
        when(postingEngineService.postJournal(any())).thenReturn(mockEntry);

        var response = tellerTransactionService.cashDeposit(
                1L,
                10L,
                25000L, // $250 deposit
                "Counter deposit",
                "priya.teller");

        assertThat(response).isNotNull();
        assertThat(response.journalReference()).isEqualTo("JE-DEP-001");
        assertThat(till.getCurrentBalance()).isEqualTo(525000L);
        assertThat(account.getLedgerBalance()).isEqualTo(125000L);

        verify(tillRepository).save(till);
        verify(accountRepository).save(account);
        verify(postingEngineService)
                .postJournal(argThat(cmd -> cmd.transactionCode() == TransactionCode.CASH_DEP
                        && cmd.legs().size() == 2));
    }

    @Test
    @DisplayName("Should reject cash deposit when till is closed")
    void testCashDepositFailsWhenTillClosed() {
        Till till = new Till(101L, "TILL-01", "USD");
        // till is not open!

        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));

        assertThatThrownBy(() -> tellerTransactionService.cashDeposit(1L, 10L, 25000L, "Deposit", "priya.teller"))
                .isInstanceOf(TillNotOpenException.class);

        verifyNoInteractions(accountRepository);
        verifyNoInteractions(postingEngineService);
    }

    @Test
    @DisplayName("Should process cash withdrawal successfully")
    void testCashWithdrawalSuccess() {
        Till till = new Till(101L, "TILL-01", "USD");
        till.openTill(5L, 500000L); // $5,000 cash in till

        Product product = new Product();
        product.setGlControlAccountNumber("201001");

        Account account = new Account();
        account.setId(10L);
        account.setAccountNumber("101011000018");
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setProduct(product);
        account.setLedgerBalance(100000L); // $1,000 balance

        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(account));
        when(businessDateProvider.getBusinessDate()).thenReturn(LocalDate.of(2026, 10, 24));

        JournalEntry mockEntry = mock(JournalEntry.class);
        when(mockEntry.getEntryReference()).thenReturn("JE-WDL-001");
        when(postingEngineService.postJournal(any())).thenReturn(mockEntry);

        var response = tellerTransactionService.cashWithdrawal(
                1L,
                10L,
                30000L, // $300 withdrawal
                "Counter withdrawal",
                "priya.teller");

        assertThat(response).isNotNull();
        assertThat(response.journalReference()).isEqualTo("JE-WDL-001");
        assertThat(till.getCurrentBalance()).isEqualTo(470000L);
        assertThat(account.getLedgerBalance()).isEqualTo(70000L);

        verify(tillRepository).save(till);
        verify(accountRepository).save(account);
        verify(postingEngineService).postJournal(argThat(cmd -> cmd.transactionCode() == TransactionCode.CASH_WDL));
    }

    @Test
    @DisplayName("Should reject cash withdrawal if account has insufficient funds")
    void testCashWithdrawalInsufficientFunds() {
        Till till = new Till(101L, "TILL-01", "USD");
        till.openTill(5L, 500000L);

        Account account = new Account();
        account.setId(10L);
        account.setAccountNumber("101011000018");
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setLedgerBalance(5000L); // only $50.00
        account.setOverdraftLimit(0L);

        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> tellerTransactionService.cashWithdrawal(
                        1L,
                        10L,
                        30000L, // requesting $300.00
                        "Counter withdrawal",
                        "priya.teller"))
                .isInstanceOf(InsufficientFundsException.class);

        verify(tillRepository, never()).save(any());
        verify(accountRepository, never()).save(any());
        verifyNoInteractions(postingEngineService);
    }
}

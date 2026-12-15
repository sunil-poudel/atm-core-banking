package com.atm.cbs.cheque.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.cheque.domain.ChequeBook;
import com.atm.cbs.cheque.domain.ChequeLeaf;
import com.atm.cbs.cheque.domain.ChequeLeafStatus;
import com.atm.cbs.cheque.repository.ChequeLeafRepository;
import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.time.BusinessDateProvider;
import com.atm.cbs.posting.domain.JournalEntry;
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
class ChequeClearingTest {

    @Mock
    private ChequeLeafRepository leafRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PostingEngineService postingEngineService;

    @Mock
    private BusinessDateProvider businessDateProvider;

    private ChequeClearingService chequeClearingService;

    @BeforeEach
    void setUp() {
        chequeClearingService = new ChequeClearingService(
                leafRepository, accountRepository, postingEngineService, businessDateProvider);
    }

    @Test
    @DisplayName("Should successfully clear valid cheque when account has sufficient funds")
    void testClearChequeSuccess() {
        Product product = new Product();
        product.setGlControlAccountNumber("201001");

        Account account = new Account();
        account.setId(10L);
        account.setAccountNumber("101011000018");
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setProduct(product);
        account.setLedgerBalance(500000L); // $5,000

        ChequeBook book = new ChequeBook();
        ChequeLeaf leaf = new ChequeLeaf(book, account, 101L);
        leaf.setChequeStatus(ChequeLeafStatus.UNUSED);

        when(leafRepository.findByAccountIdAndLeafNumber(10L, 101L)).thenReturn(Optional.of(leaf));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(account));
        when(businessDateProvider.getBusinessDate()).thenReturn(LocalDate.of(2026, 10, 24));

        JournalEntry mockEntry = mock(JournalEntry.class);
        when(mockEntry.getEntryReference()).thenReturn("JE-CHQ-001");
        when(postingEngineService.postJournal(any())).thenReturn(mockEntry);

        var result = chequeClearingService.clearInwardCheque(10L, 101L, 100000L, LocalDate.of(2026, 10, 24));

        assertThat(result).isNotNull();
        assertThat(result.journalReference()).isEqualTo("JE-CHQ-001");
        assertThat(leaf.getChequeStatus()).isEqualTo(ChequeLeafStatus.CLEARED);
        assertThat(leaf.getAmount()).isEqualTo(100000L);
        assertThat(account.getLedgerBalance()).isEqualTo(400000L);

        verify(leafRepository).save(leaf);
        verify(accountRepository).save(account);
        verify(postingEngineService).postJournal(any());
    }

    @Test
    @DisplayName("Should reject cheque clearing if leaf has been stopped")
    void testRejectStoppedCheque() {
        Account account = new Account();
        account.setId(10L);

        ChequeBook book = new ChequeBook();
        ChequeLeaf leaf = new ChequeLeaf(book, account, 101L);
        leaf.setChequeStatus(ChequeLeafStatus.STOPPED);
        leaf.setStopReason("Customer reported stolen");

        when(leafRepository.findByAccountIdAndLeafNumber(10L, 101L)).thenReturn(Optional.of(leaf));

        assertThatThrownBy(
                        () -> chequeClearingService.clearInwardCheque(10L, 101L, 100000L, LocalDate.of(2026, 10, 24)))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("Payment stopped on cheque 101");

        verifyNoInteractions(accountRepository);
        verifyNoInteractions(postingEngineService);
    }

    @Test
    @DisplayName("Should bounce cheque and record failure when account has insufficient funds")
    void testBounceChequeInsufficientFunds() {
        Product product = new Product();
        product.setGlControlAccountNumber("201001");

        Account account = new Account();
        account.setId(10L);
        account.setAccountNumber("101011000018");
        account.setAccountStatus(AccountStatus.ACTIVE);
        account.setProduct(product);
        account.setLedgerBalance(5000L); // only $50

        ChequeBook book = new ChequeBook();
        ChequeLeaf leaf = new ChequeLeaf(book, account, 101L);
        leaf.setChequeStatus(ChequeLeafStatus.UNUSED);

        when(leafRepository.findByAccountIdAndLeafNumber(10L, 101L)).thenReturn(Optional.of(leaf));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(account));

        assertThatThrownBy(
                        () -> chequeClearingService.clearInwardCheque(10L, 101L, 100000L, LocalDate.of(2026, 10, 24)))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(leaf.getChequeStatus()).isEqualTo(ChequeLeafStatus.BOUNCED);
        verify(leafRepository).save(leaf);
        verifyNoInteractions(postingEngineService);
    }
}

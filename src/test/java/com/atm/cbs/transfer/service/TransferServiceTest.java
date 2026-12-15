package com.atm.cbs.transfer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.time.BusinessDateProvider;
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
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PostingEngineService postingEngineService;

    @Mock
    private HoldManagementService holdManagementService;

    @Mock
    private LimitService limitService;

    @Mock
    private BusinessDateProvider businessDateProvider;

    private TransferService transferService;

    @BeforeEach
    void setUp() {
        transferService = new TransferService(
                accountRepository, postingEngineService, holdManagementService, limitService, businessDateProvider);
    }

    @Test
    @DisplayName("Should successfully transfer funds and lock accounts in deterministic ascending order")
    void testTransferSuccessAndDeterministicLocking() {
        // Source has ID 20, Destination has ID 10 -> Should lock 10 then 20!
        Product prod1 = new Product();
        prod1.setId(1L);
        prod1.setGlControlAccountNumber("201001");

        Account source = new Account();
        source.setId(20L);
        source.setAccountNumber("2020202020");
        source.setAccountStatus(AccountStatus.ACTIVE);
        source.setProduct(prod1);
        source.setLedgerBalance(500000L); // $5,000

        Account dest = new Account();
        dest.setId(10L);
        dest.setAccountNumber("1010101010");
        dest.setAccountStatus(AccountStatus.ACTIVE);
        dest.setProduct(prod1);
        dest.setLedgerBalance(200000L); // $2,000

        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(dest));
        when(accountRepository.findWithLockById(20L)).thenReturn(Optional.of(source));
        when(holdManagementService.getActiveHoldsTotal(20L)).thenReturn(0L);
        when(holdManagementService.getActiveLiensTotal(20L)).thenReturn(0L);
        when(businessDateProvider.getBusinessDate()).thenReturn(LocalDate.of(2026, 10, 24));

        JournalEntry mockEntry = mock(JournalEntry.class);
        when(mockEntry.getEntryReference()).thenReturn("JE-TRF-001");
        when(postingEngineService.postJournal(any())).thenReturn(mockEntry);

        var result = transferService.internalTransfer(
                20L,
                10L,
                150000L, // $1,500
                "Rent payment",
                "INTERNET_BANKING",
                "john.doe");

        assertThat(result).isNotNull();
        assertThat(result.journalReference()).isEqualTo("JE-TRF-001");
        assertThat(source.getLedgerBalance()).isEqualTo(350000L);
        assertThat(dest.getLedgerBalance()).isEqualTo(350000L);

        // Verify deterministic ascending lock order: 10L must be locked BEFORE 20L
        InOrder inOrder = inOrder(accountRepository);
        inOrder.verify(accountRepository).findWithLockById(10L);
        inOrder.verify(accountRepository).findWithLockById(20L);

        verify(limitService).validateLimit(eq(1L), eq("INTERNET_BANKING"), eq(150000L), anyLong());
        verify(postingEngineService).postJournal(argThat(cmd -> cmd.transactionCode() == TransactionCode.TRF_INT));
    }

    @Test
    @DisplayName("Should reject transfer when source account has insufficient funds due to active holds")
    void testTransferInsufficientFundsWithHold() {
        Product prod = new Product();
        prod.setId(1L);

        Account source = new Account();
        source.setId(10L);
        source.setAccountNumber("1010101010");
        source.setAccountStatus(AccountStatus.ACTIVE);
        source.setProduct(prod);
        source.setLedgerBalance(100000L); // $1,000 balance

        Account dest = new Account();
        dest.setId(20L);
        dest.setAccountNumber("2020202020");
        dest.setAccountStatus(AccountStatus.ACTIVE);
        dest.setProduct(prod);
        dest.setLedgerBalance(50000L);

        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(source));
        when(accountRepository.findWithLockById(20L)).thenReturn(Optional.of(dest));
        // Active hold of $800, so available is only $200
        when(holdManagementService.getActiveHoldsTotal(10L)).thenReturn(80000L);
        when(holdManagementService.getActiveLiensTotal(10L)).thenReturn(0L);

        // Trying to transfer $300, which exceeds available $200
        assertThatThrownBy(() ->
                        transferService.internalTransfer(10L, 20L, 30000L, "Transfer", "INTERNET_BANKING", "john.doe"))
                .isInstanceOf(InsufficientFundsException.class);

        verifyNoInteractions(postingEngineService);
    }
}

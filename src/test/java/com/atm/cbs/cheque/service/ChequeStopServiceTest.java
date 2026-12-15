package com.atm.cbs.cheque.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.cheque.domain.ChequeBook;
import com.atm.cbs.cheque.domain.ChequeLeaf;
import com.atm.cbs.cheque.domain.ChequeLeafStatus;
import com.atm.cbs.cheque.repository.ChequeLeafRepository;
import com.atm.cbs.common.exception.BankingException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChequeStopServiceTest {

    @Mock
    private ChequeLeafRepository leafRepository;

    private ChequeStopService chequeStopService;

    @BeforeEach
    void setUp() {
        chequeStopService = new ChequeStopService(leafRepository);
    }

    @Test
    @DisplayName("Should successfully place stop payment on unused cheque leaf")
    void testStopPaymentSuccess() {
        Account account = new Account();
        account.setId(10L);

        ChequeBook book = new ChequeBook();
        ChequeLeaf leaf = new ChequeLeaf(book, account, 101L);
        leaf.setChequeStatus(ChequeLeafStatus.UNUSED);

        when(leafRepository.findByAccountIdAndLeafNumber(10L, 101L)).thenReturn(Optional.of(leaf));
        when(leafRepository.save(any(ChequeLeaf.class))).thenAnswer(i -> i.getArgument(0));

        ChequeLeaf stopped = chequeStopService.stopCheque(10L, 101L, "Cheque lost in transit", "alice");

        assertThat(stopped.getChequeStatus()).isEqualTo(ChequeLeafStatus.STOPPED);
        assertThat(stopped.getStopReason()).isEqualTo("Cheque lost in transit");
        assertThat(stopped.getStoppedBy()).isEqualTo("alice");
        assertThat(stopped.getStoppedAt()).isNotNull();
        verify(leafRepository).save(leaf);
    }

    @Test
    @DisplayName("Should reject stop payment on already cleared cheque")
    void testCannotStopClearedCheque() {
        Account account = new Account();
        account.setId(10L);

        ChequeBook book = new ChequeBook();
        ChequeLeaf leaf = new ChequeLeaf(book, account, 101L);
        leaf.setChequeStatus(ChequeLeafStatus.CLEARED);

        when(leafRepository.findByAccountIdAndLeafNumber(10L, 101L)).thenReturn(Optional.of(leaf));

        assertThatThrownBy(() -> chequeStopService.stopCheque(10L, 101L, "Stop request", "alice"))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("Cannot stop cheque in status CLEARED");

        verify(leafRepository, never()).save(any());
    }
}

package com.atm.cbs.cheque.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.cheque.domain.ChequeBook;
import com.atm.cbs.cheque.domain.ChequeBookStatus;
import com.atm.cbs.cheque.domain.ChequeLeaf;
import com.atm.cbs.cheque.domain.ChequeLeafStatus;
import com.atm.cbs.cheque.repository.ChequeBookRepository;
import com.atm.cbs.cheque.repository.ChequeLeafRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChequeIssueServiceTest {

    @Mock
    private ChequeBookRepository bookRepository;

    @Mock
    private ChequeLeafRepository leafRepository;

    @Mock
    private AccountRepository accountRepository;

    private ChequeIssueService chequeIssueService;

    @BeforeEach
    void setUp() {
        chequeIssueService = new ChequeIssueService(bookRepository, leafRepository, accountRepository);
    }

    @Test
    @DisplayName("Should issue cheque book and generate sequential unused leaves")
    void testIssueChequeBook() {
        Account account = new Account();
        account.setId(10L);
        account.setAccountNumber("101011000018");

        when(accountRepository.findById(10L)).thenReturn(Optional.of(account));
        when(leafRepository.findMaxLeafNumberByAccountId(10L)).thenReturn(Optional.of(100L)); // previous ended at 100
        when(bookRepository.save(any(ChequeBook.class))).thenAnswer(i -> {
            ChequeBook b = i.getArgument(0);
            b.setId(1L);
            return b;
        });

        ChequeBook book = chequeIssueService.issueChequeBook(10L, 25, LocalDate.of(2026, 10, 24));

        assertThat(book).isNotNull();
        assertThat(book.getStatus()).isEqualTo(ChequeBookStatus.ACTIVE);
        assertThat(book.getStartLeafNumber()).isEqualTo(101L);
        assertThat(book.getEndLeafNumber()).isEqualTo(125L);
        assertThat(book.getLeafCount()).isEqualTo(25);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ChequeLeaf>> captor = ArgumentCaptor.forClass(List.class);
        verify(leafRepository).saveAll(captor.capture());
        List<ChequeLeaf> leaves = captor.getValue();

        assertThat(leaves).hasSize(25);
        assertThat(leaves.getFirst().getLeafNumber()).isEqualTo(101L);
        assertThat(leaves.getFirst().getChequeStatus()).isEqualTo(ChequeLeafStatus.UNUSED);
        assertThat(leaves.getLast().getLeafNumber()).isEqualTo(125L);
    }
}

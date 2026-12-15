package com.atm.cbs.posting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.posting.domain.*;
import com.atm.cbs.posting.repository.JournalEntryRepository;
import com.atm.cbs.posting.repository.PostingLegRepository;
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
class ReversalServiceTest {

    @Mock
    private JournalEntryRepository entryRepository;

    @Mock
    private PostingLegRepository legRepository;

    private ReversalService reversalService;

    @BeforeEach
    void setUp() {
        reversalService = new ReversalService(entryRepository, legRepository);
    }

    @Test
    @DisplayName("Should successfully reverse an active journal entry with inverted debit/credit legs")
    void testReverseJournalEntry() {
        JournalBatch batch = new JournalBatch("BATCH-001", "TELLER", LocalDate.of(2026, 10, 24), "teller1");
        batch.setId(10L);

        JournalEntry origEntry = new JournalEntry(
                batch,
                "TXN-ORIG-001",
                TransactionCode.CASH_DEP,
                LocalDate.of(2026, 10, 24),
                LocalDate.of(2026, 10, 24),
                "Initial deposit");
        origEntry.setId(100L);

        PostingLeg leg1 = new PostingLeg(origEntry, 1, 1L, "101002", DebitCredit.DEBIT, 50000L, "USD", "Cash DR");
        PostingLeg leg2 = new PostingLeg(origEntry, 2, 2L, "201001", DebitCredit.CREDIT, 50000L, "USD", "Deposit CR");

        when(entryRepository.findById(100L)).thenReturn(Optional.of(origEntry));
        when(legRepository.findByJournalEntryId(100L)).thenReturn(List.of(leg1, leg2));
        when(entryRepository.save(any(JournalEntry.class))).thenAnswer(i -> {
            JournalEntry e = i.getArgument(0);
            if (e.getId() == null) {
                e.setId(200L);
            }
            return e;
        });

        JournalEntry reversal = reversalService.reverseEntry(100L, "Correction of wrong account", "supervisor1");

        assertThat(reversal).isNotNull();
        assertThat(reversal.getTransactionCode()).isEqualTo(TransactionCode.REVERSAL);
        assertThat(origEntry.isReversed()).isTrue();
        assertThat(origEntry.getReversedByEntryId()).isEqualTo(200L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<PostingLeg>> captor = ArgumentCaptor.forClass(List.class);
        verify(legRepository).saveAll(captor.capture());
        List<PostingLeg> invertedLegs = captor.getValue();

        assertThat(invertedLegs).hasSize(2);
        PostingLeg invLeg1 = invertedLegs.get(0);
        assertThat(invLeg1.getDirection()).isEqualTo(DebitCredit.CREDIT);
        assertThat(invLeg1.getAmount()).isEqualTo(50000L);

        PostingLeg invLeg2 = invertedLegs.get(1);
        assertThat(invLeg2.getDirection()).isEqualTo(DebitCredit.DEBIT);
        assertThat(invLeg2.getAmount()).isEqualTo(50000L);
    }

    @Test
    @DisplayName("Should reject reversing an already reversed entry")
    void testCannotReverseAlreadyReversedEntry() {
        JournalBatch batch = new JournalBatch("BATCH-001", "TELLER", LocalDate.of(2026, 10, 24), "teller1");
        JournalEntry origEntry = new JournalEntry(
                batch,
                "TXN-ORIG-001",
                TransactionCode.CASH_DEP,
                LocalDate.of(2026, 10, 24),
                LocalDate.of(2026, 10, 24),
                "Initial deposit");
        origEntry.setId(100L);
        origEntry.setReversed(true);
        origEntry.setReversedByEntryId(999L);

        when(entryRepository.findById(100L)).thenReturn(Optional.of(origEntry));

        assertThatThrownBy(() -> reversalService.reverseEntry(100L, "Reverse again", "supervisor1"))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("already reversed");

        verify(legRepository, never()).saveAll(anyList());
    }
}

package com.atm.cbs.posting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.common.exception.UnbalancedJournalException;
import com.atm.cbs.posting.domain.*;
import com.atm.cbs.posting.repository.JournalBatchRepository;
import com.atm.cbs.posting.repository.JournalEntryRepository;
import com.atm.cbs.posting.repository.PostingLegRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PostingEngineTest {

    @Mock
    private JournalBatchRepository batchRepository;

    @Mock
    private JournalEntryRepository entryRepository;

    @Mock
    private PostingLegRepository legRepository;

    private PostingEngineService postingEngineService;

    @BeforeEach
    void setUp() {
        postingEngineService = new PostingEngineService(batchRepository, entryRepository, legRepository);
    }

    @Test
    @DisplayName("Should successfully post balanced double-entry journal")
    void testPostBalancedJournal() {
        when(batchRepository.save(any(JournalBatch.class))).thenAnswer(i -> i.getArgument(0));
        when(entryRepository.save(any(JournalEntry.class))).thenAnswer(i -> {
            JournalEntry e = i.getArgument(0);
            e.setId(1001L);
            return e;
        });
        when(legRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        var leg1 = new PostingEngineService.LegInstruction(1L, "101002", DebitCredit.DEBIT, 50000L, "Till cash");
        var leg2 =
                new PostingEngineService.LegInstruction(2L, "201001", DebitCredit.CREDIT, 50000L, "Customer deposit");

        var cmd = new PostingEngineService.PostJournalCommand(
                "BATCH-001",
                "TELLER",
                LocalDate.of(2026, 10, 24),
                LocalDate.of(2026, 10, 24),
                TransactionCode.CASH_DEP,
                "Counter deposit",
                "priya.teller",
                List.of(leg1, leg2));

        JournalEntry result = postingEngineService.postJournal(cmd);

        assertThat(result).isNotNull();
        assertThat(result.getTransactionCode()).isEqualTo(TransactionCode.CASH_DEP);
        verify(entryRepository).save(any(JournalEntry.class));
        verify(legRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("Should reject unbalanced journal where debit != credit")
    void testRejectUnbalancedJournal() {
        var leg1 = new PostingEngineService.LegInstruction(1L, "101002", DebitCredit.DEBIT, 50000L, "Till cash");
        var leg2 = new PostingEngineService.LegInstruction(
                2L, "201001", DebitCredit.CREDIT, 40000L, "Customer deposit"); // 10000 less!

        var cmd = new PostingEngineService.PostJournalCommand(
                "BATCH-002",
                "TELLER",
                LocalDate.of(2026, 10, 24),
                LocalDate.of(2026, 10, 24),
                TransactionCode.CASH_DEP,
                "Unbalanced deposit",
                "priya.teller",
                List.of(leg1, leg2));

        assertThatThrownBy(() -> postingEngineService.postJournal(cmd))
                .isInstanceOf(UnbalancedJournalException.class)
                .hasMessageContaining("sum of debits (50000) != sum of credits (40000)");

        verifyNoInteractions(batchRepository);
        verifyNoInteractions(entryRepository);
    }
}

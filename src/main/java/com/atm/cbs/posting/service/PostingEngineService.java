package com.atm.cbs.posting.service;

import com.atm.cbs.common.exception.UnbalancedJournalException;
import com.atm.cbs.posting.domain.*;
import com.atm.cbs.posting.repository.JournalBatchRepository;
import com.atm.cbs.posting.repository.JournalEntryRepository;
import com.atm.cbs.posting.repository.PostingLegRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostingEngineService {

    private final JournalBatchRepository batchRepository;
    private final JournalEntryRepository entryRepository;
    private final PostingLegRepository legRepository;

    public record LegInstruction(
            Long accountId, String glAccountNumber, DebitCredit direction, Long amount, String narrative) {}

    public record PostJournalCommand(
            String batchReference,
            String sourceChannel,
            LocalDate businessDate,
            LocalDate valueDate,
            TransactionCode transactionCode,
            String narrative,
            String createdByUser,
            List<LegInstruction> legs) {}

    public PostingEngineService(
            JournalBatchRepository batchRepository,
            JournalEntryRepository entryRepository,
            PostingLegRepository legRepository) {
        this.batchRepository = batchRepository;
        this.entryRepository = entryRepository;
        this.legRepository = legRepository;
    }

    @Transactional
    public JournalEntry postJournal(PostJournalCommand cmd) {
        long debitSum = 0L;
        long creditSum = 0L;

        for (LegInstruction leg : cmd.legs()) {
            if (leg.direction() == DebitCredit.DEBIT) {
                debitSum += leg.amount();
            } else if (leg.direction() == DebitCredit.CREDIT) {
                creditSum += leg.amount();
            }
        }

        if (debitSum != creditSum) {
            throw new UnbalancedJournalException(cmd.batchReference(), debitSum, creditSum);
        }

        JournalBatch batch = batchRepository
                .findByBatchReference(cmd.batchReference())
                .orElseGet(() -> batchRepository.save(new JournalBatch(
                        cmd.batchReference(), cmd.sourceChannel(), cmd.businessDate(), cmd.createdByUser())));

        String entryRef = "JE-" + UUID.randomUUID().toString().substring(0, 18).toUpperCase();
        JournalEntry entry = new JournalEntry(
                batch, entryRef, cmd.transactionCode(), cmd.businessDate(), cmd.valueDate(), cmd.narrative());

        JournalEntry savedEntry = entryRepository.save(entry);

        List<PostingLeg> legsToSave = new ArrayList<>();
        int seq = 1;
        for (LegInstruction leg : cmd.legs()) {
            PostingLeg postingLeg = new PostingLeg(
                    savedEntry,
                    seq++,
                    leg.accountId(),
                    leg.glAccountNumber(),
                    leg.direction(),
                    leg.amount(),
                    "USD",
                    leg.narrative());
            legsToSave.add(postingLeg);
        }

        legRepository.saveAll(legsToSave);
        return savedEntry;
    }
}

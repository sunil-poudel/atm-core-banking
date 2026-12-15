package com.atm.cbs.posting.service;

import com.atm.cbs.common.exception.AlreadyReversedException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.domain.PostingLeg;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.repository.JournalEntryRepository;
import com.atm.cbs.posting.repository.PostingLegRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReversalService {

    private final JournalEntryRepository entryRepository;
    private final PostingLegRepository legRepository;

    public ReversalService(JournalEntryRepository entryRepository, PostingLegRepository legRepository) {
        this.entryRepository = entryRepository;
        this.legRepository = legRepository;
    }

    @Transactional
    public JournalEntry reverseEntry(Long originalEntryId, String reason, String initiatedByUser) {
        JournalEntry originalEntry = entryRepository
                .findById(originalEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("JournalEntry", originalEntryId));

        if (originalEntry.isReversed()) {
            throw new AlreadyReversedException(originalEntryId, originalEntry.getReversedByEntryId());
        }

        String revRef = "REV-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        JournalEntry reversalEntry = new JournalEntry(
                originalEntry.getBatch(),
                revRef,
                TransactionCode.REVERSAL,
                originalEntry.getBusinessDate(),
                originalEntry.getValueDate(),
                "Reversal of " + originalEntry.getEntryReference() + ": " + reason);

        JournalEntry savedReversal = entryRepository.save(reversalEntry);

        originalEntry.setReversed(true);
        originalEntry.setReversedByEntryId(savedReversal.getId());
        entryRepository.save(originalEntry);

        List<PostingLeg> originalLegs = legRepository.findByJournalEntryId(originalEntryId);
        List<PostingLeg> reversalLegs = new ArrayList<>();
        int seq = 1;
        for (PostingLeg origLeg : originalLegs) {
            PostingLeg revLeg = new PostingLeg(
                    savedReversal,
                    seq++,
                    origLeg.getAccountId(),
                    origLeg.getGlAccountNumber(),
                    origLeg.getDirection().inverse(),
                    origLeg.getAmount(),
                    origLeg.getCurrency(),
                    "Reversal leg: " + (origLeg.getNarrative() != null ? origLeg.getNarrative() : ""));
            reversalLegs.add(revLeg);
        }

        legRepository.saveAll(reversalLegs);
        return savedReversal;
    }
}

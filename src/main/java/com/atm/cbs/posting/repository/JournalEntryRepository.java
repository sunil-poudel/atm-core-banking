package com.atm.cbs.posting.repository;

import com.atm.cbs.posting.domain.JournalEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    Optional<JournalEntry> findByEntryReference(String entryReference);

    List<JournalEntry> findByBatchId(Long batchId);

    List<JournalEntry> findByBusinessDate(LocalDate businessDate);
}

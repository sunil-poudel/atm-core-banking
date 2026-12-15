package com.atm.cbs.posting.repository;

import com.atm.cbs.posting.domain.JournalBatch;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JournalBatchRepository extends JpaRepository<JournalBatch, Long> {
    Optional<JournalBatch> findByBatchReference(String batchReference);

    List<JournalBatch> findByBusinessDate(LocalDate businessDate);
}

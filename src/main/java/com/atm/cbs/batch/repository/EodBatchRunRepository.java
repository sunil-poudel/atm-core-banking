package com.atm.cbs.batch.repository;

import com.atm.cbs.batch.domain.EodBatchRun;
import com.atm.cbs.batch.domain.EodBatchStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EodBatchRunRepository extends JpaRepository<EodBatchRun, Long> {
    Optional<EodBatchRun> findByBatchRunReference(String reference);

    Optional<EodBatchRun> findFirstByBusinessDateOrderByStartedAtDesc(LocalDate businessDate);

    List<EodBatchRun> findByStatus(EodBatchStatus status);
}

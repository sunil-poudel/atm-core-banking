package com.atm.cbs.batch.repository;

import com.atm.cbs.batch.domain.EodStepExecution;
import com.atm.cbs.batch.domain.EodStepStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EodStepExecutionRepository extends JpaRepository<EodStepExecution, Long> {
    List<EodStepExecution> findByBatchRunIdOrderByStepSequenceAsc(Long batchRunId);

    Optional<EodStepExecution> findByBatchRunIdAndStepSequence(Long batchRunId, int stepSequence);

    List<EodStepExecution> findByBatchRunIdAndStatus(Long batchRunId, EodStepStatus status);
}

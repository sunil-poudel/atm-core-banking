package com.atm.cbs.reconciliation.repository;

import com.atm.cbs.reconciliation.domain.ReconStatus;
import com.atm.cbs.reconciliation.domain.ReconType;
import com.atm.cbs.reconciliation.domain.ReconciliationRun;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReconciliationRunRepository extends JpaRepository<ReconciliationRun, Long> {
    Optional<ReconciliationRun> findByRunReference(String runReference);

    List<ReconciliationRun> findByBusinessDateAndReconType(LocalDate businessDate, ReconType reconType);

    List<ReconciliationRun> findByStatus(ReconStatus status);
}

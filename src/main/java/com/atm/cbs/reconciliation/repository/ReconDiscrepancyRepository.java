package com.atm.cbs.reconciliation.repository;

import com.atm.cbs.reconciliation.domain.ReconDiscrepancy;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReconDiscrepancyRepository extends JpaRepository<ReconDiscrepancy, Long> {
    List<ReconDiscrepancy> findByReconciliationRunId(Long runId);

    List<ReconDiscrepancy> findByResolvedFalse();
}

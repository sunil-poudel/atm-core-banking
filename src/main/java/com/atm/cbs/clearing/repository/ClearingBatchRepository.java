package com.atm.cbs.clearing.repository;

import com.atm.cbs.clearing.domain.ClearingBatch;
import com.atm.cbs.clearing.domain.ClearingBatchStatus;
import com.atm.cbs.clearing.domain.ClearingDirection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClearingBatchRepository extends JpaRepository<ClearingBatch, Long> {
    Optional<ClearingBatch> findByBatchNumber(String batchNumber);

    List<ClearingBatch> findByBusinessDateAndStatus(LocalDate businessDate, ClearingBatchStatus status);

    List<ClearingBatch> findByClearingDirectionAndStatus(ClearingDirection direction, ClearingBatchStatus status);
}

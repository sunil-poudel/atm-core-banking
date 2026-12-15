package com.atm.cbs.clearing.repository;

import com.atm.cbs.clearing.domain.ClearingDirection;
import com.atm.cbs.clearing.domain.InterbankTransfer;
import com.atm.cbs.clearing.domain.InterbankTransferStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InterbankTransferRepository extends JpaRepository<InterbankTransfer, Long> {
    Optional<InterbankTransfer> findByTransferReference(String transferReference);

    List<InterbankTransfer> findByClearingBatchId(Long clearingBatchId);

    List<InterbankTransfer> findByDirectionAndStatus(ClearingDirection direction, InterbankTransferStatus status);
}

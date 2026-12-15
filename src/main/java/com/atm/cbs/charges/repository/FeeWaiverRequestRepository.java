package com.atm.cbs.charges.repository;

import com.atm.cbs.charges.domain.FeeWaiverRequest;
import com.atm.cbs.charges.domain.FeeWaiverStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FeeWaiverRequestRepository extends JpaRepository<FeeWaiverRequest, Long> {
    List<FeeWaiverRequest> findByAccountIdAndStatus(Long accountId, FeeWaiverStatus status);

    List<FeeWaiverRequest> findByStatus(FeeWaiverStatus status);

    List<FeeWaiverRequest> findByAccountIdAndFeeScheduleIdAndStatus(
            Long accountId, Long feeScheduleId, FeeWaiverStatus status);
}

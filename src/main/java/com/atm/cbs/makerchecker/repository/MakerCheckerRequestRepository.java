package com.atm.cbs.makerchecker.repository;

import com.atm.cbs.makerchecker.domain.ApprovalStatus;
import com.atm.cbs.makerchecker.domain.MakerCheckerRequest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MakerCheckerRequestRepository extends JpaRepository<MakerCheckerRequest, Long> {
    List<MakerCheckerRequest> findByStatus(ApprovalStatus status);

    List<MakerCheckerRequest> findByBranchIdAndStatus(Long branchId, ApprovalStatus status);

    List<MakerCheckerRequest> findByMakerUserId(Long makerUserId);
}

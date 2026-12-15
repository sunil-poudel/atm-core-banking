package com.atm.cbs.organization.repository;

import com.atm.cbs.organization.domain.Till;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TillRepository extends JpaRepository<Till, Long> {

    Optional<Till> findByTillCode(String tillCode);

    List<Till> findByBranchId(Long branchId);

    Optional<Till> findByAssignedUserIdAndOpenTrue(Long userId);

    List<Till> findByOpenTrue();
}

package com.atm.cbs.identity.repository;

import com.atm.cbs.identity.domain.StaffUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {

    Optional<StaffUser> findByUsername(String username);

    Optional<StaffUser> findByEmail(String email);

    List<StaffUser> findByBranchId(Long branchId);
}

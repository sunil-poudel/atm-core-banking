package com.atm.cbs.organization.repository;

import com.atm.cbs.organization.domain.Vault;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VaultRepository extends JpaRepository<Vault, Long> {

    List<Vault> findByBranchId(Long branchId);

    Optional<Vault> findByBranchIdAndCurrency(Long branchId, String currency);
}

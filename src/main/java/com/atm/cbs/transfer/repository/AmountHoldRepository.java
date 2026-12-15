package com.atm.cbs.transfer.repository;

import com.atm.cbs.transfer.domain.AmountHold;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AmountHoldRepository extends JpaRepository<AmountHold, Long> {
    Optional<AmountHold> findByHoldReference(String holdReference);

    @Query("SELECT h FROM AmountHold h WHERE h.account.id = :accountId AND h.status = 'ACTIVE'")
    List<AmountHold> findActiveHoldsByAccountId(@Param("accountId") Long accountId);
}

package com.atm.cbs.deposit.repository;

import com.atm.cbs.deposit.domain.RecurringDeposit;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RecurringDepositRepository extends JpaRepository<RecurringDeposit, Long> {
    Optional<RecurringDeposit> findByAccountId(Long accountId);
}

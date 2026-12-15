package com.atm.cbs.deposit.repository;

import com.atm.cbs.deposit.domain.DepositStatus;
import com.atm.cbs.deposit.domain.FixedDeposit;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FixedDepositRepository extends JpaRepository<FixedDeposit, Long> {
    Optional<FixedDeposit> findByAccountId(Long accountId);

    List<FixedDeposit> findByDepositStatusAndMaturityDateLessThanEqual(DepositStatus status, LocalDate date);
}

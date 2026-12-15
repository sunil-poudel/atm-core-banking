package com.atm.cbs.batch.repository;

import com.atm.cbs.batch.domain.AccountBalanceDailySnapshot;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountBalanceDailySnapshotRepository extends JpaRepository<AccountBalanceDailySnapshot, Long> {
    Optional<AccountBalanceDailySnapshot> findByBusinessDateAndAccountId(LocalDate businessDate, Long accountId);

    List<AccountBalanceDailySnapshot> findByBusinessDate(LocalDate businessDate);
}

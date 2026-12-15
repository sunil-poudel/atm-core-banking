package com.atm.cbs.deposit.repository;

import com.atm.cbs.deposit.domain.InstalmentStatus;
import com.atm.cbs.deposit.domain.RdInstalmentSchedule;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RdInstalmentScheduleRepository extends JpaRepository<RdInstalmentSchedule, Long> {
    List<RdInstalmentSchedule> findByRecurringDepositIdOrderByInstalmentNumberAsc(Long recurringDepositId);

    Optional<RdInstalmentSchedule> findByRecurringDepositIdAndInstalmentNumber(
            Long recurringDepositId, int instalmentNumber);

    List<RdInstalmentSchedule> findByDueDateLessThanEqualAndStatus(LocalDate date, InstalmentStatus status);
}

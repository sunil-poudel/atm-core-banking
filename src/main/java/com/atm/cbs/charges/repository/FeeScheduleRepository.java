package com.atm.cbs.charges.repository;

import com.atm.cbs.charges.domain.FeeFrequency;
import com.atm.cbs.charges.domain.FeeSchedule;
import com.atm.cbs.charges.domain.FeeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FeeScheduleRepository extends JpaRepository<FeeSchedule, Long> {
    Optional<FeeSchedule> findByFeeCode(String feeCode);

    List<FeeSchedule> findByFeeTypeAndIsActiveTrue(FeeType feeType);

    List<FeeSchedule> findByProductIdAndFeeTypeAndIsActiveTrue(Long productId, FeeType feeType);

    List<FeeSchedule> findByFeeTypeAndFrequencyAndIsActiveTrue(FeeType feeType, FeeFrequency frequency);
}

package com.atm.cbs.si.repository;

import com.atm.cbs.si.domain.SiStatus;
import com.atm.cbs.si.domain.StandingInstruction;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StandingInstructionRepository extends JpaRepository<StandingInstruction, Long> {
    Optional<StandingInstruction> findByInstructionReference(String instructionReference);

    List<StandingInstruction> findByNextExecutionDateLessThanEqualAndStatus(LocalDate date, SiStatus status);

    List<StandingInstruction> findBySourceAccountId(Long sourceAccountId);
}

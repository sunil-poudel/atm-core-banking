package com.atm.cbs.si.repository;

import com.atm.cbs.si.domain.SiExecutionLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SiExecutionLogRepository extends JpaRepository<SiExecutionLog, Long> {
    List<SiExecutionLog> findByInstructionIdOrderByExecutedAtDesc(Long instructionId);
}

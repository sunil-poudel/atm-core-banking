package com.atm.cbs.compliance.repository;

import com.atm.cbs.compliance.domain.AmlCase;
import com.atm.cbs.compliance.domain.CaseStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AmlCaseRepository extends JpaRepository<AmlCase, Long> {
    Optional<AmlCase> findByCaseReference(String caseReference);

    List<AmlCase> findByStatus(CaseStatus status);

    List<AmlCase> findByAssignedOfficerId(Long assignedOfficerId);
}

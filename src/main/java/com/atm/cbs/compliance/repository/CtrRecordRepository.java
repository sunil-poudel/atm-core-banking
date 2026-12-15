package com.atm.cbs.compliance.repository;

import com.atm.cbs.compliance.domain.CtrFiledStatus;
import com.atm.cbs.compliance.domain.CtrRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CtrRecordRepository extends JpaRepository<CtrRecord, Long> {
    Optional<CtrRecord> findByTransactionReference(String txRef);

    List<CtrRecord> findByCustomerIdAndBusinessDate(Long customerId, LocalDate businessDate);

    List<CtrRecord> findByBusinessDateAndFiledStatus(LocalDate businessDate, CtrFiledStatus filedStatus);
}

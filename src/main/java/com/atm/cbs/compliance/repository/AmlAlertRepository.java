package com.atm.cbs.compliance.repository;

import com.atm.cbs.compliance.domain.AlertStatus;
import com.atm.cbs.compliance.domain.AlertType;
import com.atm.cbs.compliance.domain.AmlAlert;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AmlAlertRepository extends JpaRepository<AmlAlert, Long> {
    Optional<AmlAlert> findByAlertReference(String alertReference);

    List<AmlAlert> findByCustomerId(Long customerId);

    List<AmlAlert> findByStatus(AlertStatus status);

    List<AmlAlert> findByAlertTypeAndBusinessDate(AlertType alertType, LocalDate businessDate);
}

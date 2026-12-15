package com.atm.cbs.outbox.repository;

import com.atm.cbs.outbox.domain.DevNotification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DevNotificationRepository extends JpaRepository<DevNotification, Long> {
    List<DevNotification> findByRecipientOrderByCreatedAtDesc(String recipient);

    List<DevNotification> findTop100ByOrderByCreatedAtDesc();
}

package com.atm.cbs.outbox.repository;

import com.atm.cbs.outbox.domain.OutboxEvent;
import com.atm.cbs.outbox.domain.OutboxEventStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    Optional<OutboxEvent> findByEventId(String eventId);

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEventStatus status);

    List<OutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus status);
}

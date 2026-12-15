package com.atm.cbs.outbox.service;

import com.atm.cbs.outbox.domain.NotificationChannel;
import com.atm.cbs.outbox.domain.OutboxEvent;
import com.atm.cbs.outbox.domain.OutboxEventStatus;
import com.atm.cbs.outbox.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxPublisherService {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherService.class);
    private static final int MAX_RETRIES = 3;

    private final OutboxEventRepository outboxRepository;
    private final DevNotificationService notificationService;
    private final ObjectMapper objectMapper;

    public OutboxPublisherService(
            OutboxEventRepository outboxRepository,
            DevNotificationService notificationService,
            ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OutboxEvent recordEvent(String aggregateType, String aggregateId, String eventType, Object payload) {
        String payloadJson;
        if (payload instanceof String str) {
            payloadJson = str;
        } else {
            try {
                payloadJson = objectMapper.writeValueAsString(payload);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Failed to serialize outbox event payload", e);
            }
        }

        String eventId = UUID.randomUUID().toString();
        OutboxEvent event = new OutboxEvent(eventId, aggregateType, aggregateId, eventType, payloadJson);
        return outboxRepository.save(event);
    }

    @Transactional
    public int publishPendingEvents() {
        List<OutboxEvent> pendingEvents =
                outboxRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING);
        int publishedCount = 0;

        for (OutboxEvent event : pendingEvents) {
            try {
                dispatch(event);
                event.setStatus(OutboxEventStatus.PUBLISHED);
                event.setPublishedAt(Instant.now());
                outboxRepository.save(event);
                publishedCount++;
            } catch (Exception ex) {
                log.error("Failed to publish outbox event {}: {}", event.getEventId(), ex.getMessage(), ex);
                int newRetry = event.getRetryCount() + 1;
                event.setRetryCount(newRetry);
                if (newRetry >= MAX_RETRIES) {
                    event.setStatus(OutboxEventStatus.FAILED);
                }
                outboxRepository.save(event);
            }
        }

        return publishedCount;
    }

    private void dispatch(OutboxEvent event) {
        log.info(
                "[OUTBOX RELAY] Relaying event: id={}, type={}, aggregate={}:{}",
                event.getEventId(),
                event.getEventType(),
                event.getAggregateType(),
                event.getAggregateId());

        // Forward to dev notification dispatcher
        String summary = String.format(
                "Event %s on %s:%s", event.getEventType(), event.getAggregateType(), event.getAggregateId());
        notificationService.sendNotification(
                "dev-outbox@cbs.internal",
                NotificationChannel.EMAIL,
                "Outbox Relay: " + event.getEventType(),
                summary + " | Payload: " + event.getPayload());
    }
}

package com.atm.cbs.outbox.api;

import com.atm.cbs.outbox.domain.DevNotification;
import com.atm.cbs.outbox.domain.OutboxEvent;
import com.atm.cbs.outbox.domain.OutboxEventStatus;
import com.atm.cbs.outbox.repository.DevNotificationRepository;
import com.atm.cbs.outbox.repository.OutboxEventRepository;
import com.atm.cbs.outbox.service.OutboxPublisherService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dev")
public class DevNotificationController {

    private final DevNotificationRepository notificationRepository;
    private final OutboxEventRepository outboxRepository;
    private final OutboxPublisherService publisherService;

    public record PublishResponse(int publishedCount) {}

    public DevNotificationController(
            DevNotificationRepository notificationRepository,
            OutboxEventRepository outboxRepository,
            OutboxPublisherService publisherService) {
        this.notificationRepository = notificationRepository;
        this.outboxRepository = outboxRepository;
        this.publisherService = publisherService;
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<DevNotification>> getNotifications(@RequestParam(required = false) String recipient) {
        if (recipient != null && !recipient.isBlank()) {
            return ResponseEntity.ok(notificationRepository.findByRecipientOrderByCreatedAtDesc(recipient));
        }
        return ResponseEntity.ok(notificationRepository.findTop100ByOrderByCreatedAtDesc());
    }

    @GetMapping("/outbox")
    public ResponseEntity<List<OutboxEvent>> getOutboxEvents(@RequestParam(required = false) OutboxEventStatus status) {
        if (status != null) {
            return ResponseEntity.ok(outboxRepository.findByStatusOrderByCreatedAtAsc(status));
        }
        return ResponseEntity.ok(outboxRepository.findAll());
    }

    @PostMapping("/outbox/publish")
    public ResponseEntity<PublishResponse> publishPending() {
        int count = publisherService.publishPendingEvents();
        return ResponseEntity.ok(new PublishResponse(count));
    }
}

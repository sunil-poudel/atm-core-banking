package com.atm.cbs.outbox.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.outbox.domain.DevNotification;
import com.atm.cbs.outbox.domain.NotificationChannel;
import com.atm.cbs.outbox.domain.OutboxEvent;
import com.atm.cbs.outbox.domain.OutboxEventStatus;
import com.atm.cbs.outbox.repository.DevNotificationRepository;
import com.atm.cbs.outbox.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherTest {

    @Mock
    private OutboxEventRepository outboxRepository;

    @Mock
    private DevNotificationRepository notificationRepository;

    private DevNotificationService notificationService;
    private OutboxPublisherService publisherService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        notificationService = new DevNotificationService(notificationRepository);
        publisherService = new OutboxPublisherService(outboxRepository, notificationService, objectMapper);
    }

    @Test
    @DisplayName("Record outbox event serializes payload to JSON and saves in PENDING state")
    void testRecordEvent() {
        when(outboxRepository.save(any(OutboxEvent.class))).thenAnswer(i -> {
            OutboxEvent e = i.getArgument(0);
            e.setId(1L);
            return e;
        });

        Map<String, Object> payload = Map.of(
                "accountNumber", "001-SAV-000102-4",
                "cif", "CIF-101",
                "product", "SAVINGS");

        OutboxEvent event = publisherService.recordEvent("Account", "001-SAV-000102-4", "AccountOpenedEvent", payload);

        assertThat(event.getId()).isEqualTo(1L);
        assertThat(event.getAggregateType()).isEqualTo("Account");
        assertThat(event.getAggregateId()).isEqualTo("001-SAV-000102-4");
        assertThat(event.getEventType()).isEqualTo("AccountOpenedEvent");
        assertThat(event.getStatus()).isEqualTo(OutboxEventStatus.PENDING);
        assertThat(event.getPayload()).contains("001-SAV-000102-4");
        assertThat(event.getRetryCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("Publish pending events relays to notification dispatcher and transitions status to PUBLISHED")
    void testPublishPendingEventsSuccess() {
        OutboxEvent event1 = new OutboxEvent(
                UUID.randomUUID().toString(),
                "Account",
                "ACC-1",
                "AccountOpenedEvent",
                "{\"accountNumber\":\"ACC-1\"}");
        OutboxEvent event2 = new OutboxEvent(
                UUID.randomUUID().toString(), "JournalEntry", "TX-1", "TransactionPostedEvent", "{\"amount\":10000}");

        when(outboxRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .thenReturn(List.of(event1, event2));
        when(notificationRepository.save(any(DevNotification.class))).thenAnswer(i -> {
            DevNotification n = i.getArgument(0);
            n.setId(1L);
            return n;
        });

        int published = publisherService.publishPendingEvents();

        assertThat(published).isEqualTo(2);
        assertThat(event1.getStatus()).isEqualTo(OutboxEventStatus.PUBLISHED);
        assertThat(event1.getPublishedAt()).isNotNull();
        assertThat(event2.getStatus()).isEqualTo(OutboxEventStatus.PUBLISHED);
        assertThat(event2.getPublishedAt()).isNotNull();

        verify(outboxRepository, times(2)).save(any(OutboxEvent.class));
        verify(notificationRepository, times(2)).save(any(DevNotification.class));
    }

    @Test
    @DisplayName("Failed dispatch increments retry count; transitions to FAILED on 3rd failure")
    void testFailedDispatchTransitionsToFailed() {
        OutboxEvent event = new OutboxEvent(UUID.randomUUID().toString(), "Account", "ACC-FAIL", "TestEvent", "{}");
        event.setRetryCount(2); // Already failed twice

        when(outboxRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING))
                .thenReturn(List.of(event));
        when(notificationRepository.save(any())).thenThrow(new RuntimeException("Simulated notification broker error"));

        int published = publisherService.publishPendingEvents();

        assertThat(published).isEqualTo(0);
        assertThat(event.getRetryCount()).isEqualTo(3);
        assertThat(event.getStatus()).isEqualTo(OutboxEventStatus.FAILED);
        verify(outboxRepository).save(event);
    }

    @Test
    @DisplayName("DevNotificationService saves notification with SENT status")
    void testSendDevNotification() {
        when(notificationRepository.save(any(DevNotification.class))).thenAnswer(i -> {
            DevNotification n = i.getArgument(0);
            n.setId(10L);
            return n;
        });

        DevNotification notif = notificationService.sendNotification(
                "customer@example.com",
                NotificationChannel.EMAIL,
                "Welcome to Core Banking",
                "Your account is now active.");

        assertThat(notif.getId()).isEqualTo(10L);
        assertThat(notif.getRecipient()).isEqualTo("customer@example.com");
        assertThat(notif.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(notif.getSentStatus()).isEqualTo(com.atm.cbs.outbox.domain.NotificationSentStatus.SENT);
    }
}

package com.atm.cbs.outbox.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "dev_notification")
public class DevNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient", nullable = false, length = 128)
    private String recipient;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 16)
    private NotificationChannel channel;

    @Column(name = "subject", length = 255)
    private String subject;

    @Column(name = "message_content", nullable = false, columnDefinition = "TEXT")
    private String messageContent;

    @Enumerated(EnumType.STRING)
    @Column(name = "sent_status", nullable = false, length = 16)
    private NotificationSentStatus sentStatus = NotificationSentStatus.SENT;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected DevNotification() {}

    public DevNotification(String recipient, NotificationChannel channel, String subject, String messageContent) {
        this.recipient = recipient;
        this.channel = channel;
        this.subject = subject;
        this.messageContent = messageContent;
        this.sentStatus = NotificationSentStatus.SENT;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public void setChannel(NotificationChannel channel) {
        this.channel = channel;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getMessageContent() {
        return messageContent;
    }

    public void setMessageContent(String messageContent) {
        this.messageContent = messageContent;
    }

    public NotificationSentStatus getSentStatus() {
        return sentStatus;
    }

    public void setSentStatus(NotificationSentStatus sentStatus) {
        this.sentStatus = sentStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

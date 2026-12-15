package com.atm.cbs.outbox.service;

import com.atm.cbs.outbox.domain.DevNotification;
import com.atm.cbs.outbox.domain.NotificationChannel;
import com.atm.cbs.outbox.repository.DevNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DevNotificationService {

    private static final Logger log = LoggerFactory.getLogger(DevNotificationService.class);

    private final DevNotificationRepository notificationRepository;

    public DevNotificationService(DevNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public DevNotification sendNotification(
            String recipient, NotificationChannel channel, String subject, String messageContent) {
        log.info(
                "[DEV NOTIFICATION DISPATCH] [{}] Recipient: '{}', Subject: '{}', Content: '{}'",
                channel,
                recipient,
                subject,
                messageContent);

        DevNotification notification = new DevNotification(recipient, channel, subject, messageContent);
        return notificationRepository.save(notification);
    }
}

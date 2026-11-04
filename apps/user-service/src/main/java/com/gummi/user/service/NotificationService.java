package com.gummi.user.service;

import com.gummi.user.dto.NotificationFeed;
import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.Notification;
import com.gummi.user.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationService {

    private static final int FEED_SIZE = 30;

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public Notification send(SendNotificationRequest request) {
        return notifications.save(new Notification(request.userId(), request.message().trim(), request.link().trim()));
    }

    public NotificationFeed feed(UUID userId) {
        return new NotificationFeed(
                notifications.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, FEED_SIZE)),
                notifications.countByUserIdAndReadAtIsNull(userId)
        );
    }

    /** Marks one notification read, or all of them when no ID is given. Only ever the person's own. */
    @Transactional
    public NotificationFeed markRead(UUID userId, UUID notificationId) {
        if (notificationId == null) {
            notifications.markAllRead(userId, Instant.now());
        } else {
            notifications.findById(notificationId)
                    .filter(n -> n.getUserId().equals(userId))
                    .ifPresent(Notification::markRead);
        }
        return feed(userId);
    }
}

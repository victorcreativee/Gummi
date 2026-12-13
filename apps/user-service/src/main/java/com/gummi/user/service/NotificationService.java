package com.gummi.user.service;

import com.gummi.user.dto.NotificationFeed;
import com.gummi.user.dto.NotificationSettingsRequest;
import com.gummi.user.dto.NotificationSettingsView;
import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.Notification;
import com.gummi.user.model.NotificationKind;
import com.gummi.user.model.NotificationSettings;
import com.gummi.user.repository.CommunityRepository;
import com.gummi.user.repository.NotificationRepository;
import com.gummi.user.repository.NotificationSettingsRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class NotificationService {

    private static final int FEED_SIZE = 30;

    private final NotificationRepository notifications;
    private final NotificationSettingsRepository settings;
    private final CommunityRepository communities;

    public NotificationService(NotificationRepository notifications, NotificationSettingsRepository settings,
                               CommunityRepository communities) {
        this.notifications = notifications;
        this.settings = settings;
        this.communities = communities;
    }

    /** Quiet notifications are kept, already read: in the list, but not counted as new. */
    public Notification send(SendNotificationRequest request) {
        String link = request.link().trim();
        Notification notification = new Notification(request.userId(), request.message().trim(), link);
        if (!Boolean.TRUE.equals(request.important())
                && settings.findById(request.userId()).map(s -> s.isQuiet(link)).orElse(false)) {
            notification.markRead();
        }
        return notifications.save(notification);
    }

    public NotificationSettingsView settings(UUID userId) {
        NotificationSettings mine = settings.findById(userId).orElseGet(() -> new NotificationSettings(userId));
        var quiet = mine.quietKinds();
        List<NotificationSettingsView.Kind> kinds = Arrays.stream(NotificationKind.values())
                .map(k -> new NotificationSettingsView.Kind(k.name(), k.label(), k.detail(), !quiet.contains(k))).toList();
        var muted = mine.mutedCommunities();
        Map<UUID, String> names = new HashMap<>();
        if (!muted.isEmpty()) communities.findAllById(muted).forEach(c -> names.put(c.getId(), c.getName()));
        List<NotificationSettingsView.Muted> mutedList = muted.stream()
                .map(id -> new NotificationSettingsView.Muted(id, names.getOrDefault(id, "A removed community"))).toList();
        return new NotificationSettingsView(kinds, mutedList);
    }

    @Transactional
    public NotificationSettingsView update(NotificationSettingsRequest request) {
        NotificationSettings mine = settings.findById(request.userId()).orElseGet(() -> new NotificationSettings(request.userId()));
        if (request.kind() != null && request.on() != null) {
            mine.setQuiet(request.kind(), !request.on());
        } else if (request.communityId() != null && request.muted() != null) {
            if (request.muted() && communities.findById(request.communityId()).filter(c -> !c.isRemoved()).isEmpty()) {
                throw new IllegalArgumentException("We couldn't find that community.");
            }
            mine.setCommunityMuted(request.communityId(), request.muted());
        } else {
            throw new IllegalArgumentException("Say what to change.");
        }
        settings.save(mine);
        return settings(request.userId());
    }

    /** Whether this person has muted one community, for its page. */
    public boolean isCommunityMuted(UUID userId, UUID communityId) {
        return settings.findById(userId).map(s -> s.mutedCommunities().contains(communityId)).orElse(false);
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

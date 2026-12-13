package com.gummi.user.controller;

import com.gummi.user.dto.NotificationActor;
import com.gummi.user.dto.NotificationFeed;
import com.gummi.user.dto.NotificationSettingsRequest;
import com.gummi.user.dto.NotificationSettingsView;
import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /** For other services only: the gateway has no route to it. */
    @PostMapping("/internal/notifications")
    public ResponseEntity<Void> send(@Valid @RequestBody SendNotificationRequest request) {
        notificationService.send(request);
        return ResponseEntity.noContent().build();
    }

    /** POSTs so the gateway checks the token: a person's notifications are private. */
    @PostMapping("/api/notifications/feed")
    public NotificationFeed feed(@Valid @RequestBody NotificationActor actor) {
        return notificationService.feed(actor.userId());
    }

    @PostMapping("/api/notifications/settings")
    public NotificationSettingsView settings(@Valid @RequestBody NotificationActor actor) {
        return notificationService.settings(actor.userId());
    }

    @PostMapping("/api/notifications/settings/update")
    public NotificationSettingsView updateSettings(@Valid @RequestBody NotificationSettingsRequest request) {
        return notificationService.update(request);
    }

    /** Whether the person has muted this community, for the community page. */
    @PostMapping("/api/notifications/settings/community/{communityId}")
    public java.util.Map<String, Boolean> communityMuted(@PathVariable java.util.UUID communityId, @Valid @RequestBody NotificationActor actor) {
        return java.util.Map.of("muted", notificationService.isCommunityMuted(actor.userId(), communityId));
    }

    @PostMapping("/api/notifications/read")
    public NotificationFeed markRead(@Valid @RequestBody NotificationActor actor) {
        return notificationService.markRead(actor.userId(), actor.notificationId());
    }
}

package com.gummi.user.controller;

import com.gummi.user.dto.NotificationActor;
import com.gummi.user.dto.NotificationFeed;
import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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

    @PostMapping("/api/notifications/read")
    public NotificationFeed markRead(@Valid @RequestBody NotificationActor actor) {
        return notificationService.markRead(actor.userId(), actor.notificationId());
    }
}

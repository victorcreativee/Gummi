package com.gummi.user.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Something that happened that a person should know about, with a link to where it happened. */
@Entity
@Table(name = "notifications", indexes = @Index(name = "idx_notifications_user", columnList = "userId, createdAt"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 300)
    private String message;

    @Column(nullable = false, length = 300)
    private String link;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant readAt;

    public Notification() {
    }

    public Notification(UUID userId, String message, String link) {
        this.userId = userId;
        this.message = message;
        this.link = link;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getMessage() {
        return message;
    }

    public String getLink() {
        return link;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReadAt() {
        return readAt;
    }

    public void markRead() {
        if (readAt == null) {
            readAt = Instant.now();
        }
    }
}

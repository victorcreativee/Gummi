package com.gummi.user.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Something someone wants to come back to. Only they ever see their saved list. */
@Entity
@Table(name = "saved_items", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "kind", "targetId"}))
public class SavedItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SavedKind kind;

    @Column(nullable = false)
    private UUID targetId;

    /** The title when it was saved, so the list reads well without asking every service. */
    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false)
    private Instant savedAt = Instant.now();

    /** When a "closes soon" reminder went out, so it goes out once. */
    private Instant remindedAt;

    protected SavedItem() {
    }

    public SavedItem(UUID userId, SavedKind kind, UUID targetId, String title) {
        this.userId = userId;
        this.kind = kind;
        this.targetId = targetId;
        this.title = title;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public SavedKind getKind() { return kind; }
    public UUID getTargetId() { return targetId; }
    public String getTitle() { return title; }
    public Instant getSavedAt() { return savedAt; }
    public String getLink() { return kind.linkTo(targetId); }
    public Instant getRemindedAt() { return remindedAt; }
    public void reminded(Instant at) { this.remindedAt = at; }
}

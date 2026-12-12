package com.gummi.learning.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * An attendee's rating of a session they had a seat in. The host reads it without a name;
 * the public sees the comment, with a first name, only when the attendee shares it.
 */
@Entity
@Table(name = "session_feedback", uniqueConstraints = @UniqueConstraint(columnNames = {"sessionId", "userId"}),
        indexes = @Index(columnList = "hostId"))
public class SessionFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID sessionId;

    @Column(nullable = false)
    private UUID hostId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 60)
    private String firstName;

    @Column(nullable = false)
    private int rating;

    @Column(length = 600)
    private String comment;

    @Column(nullable = false)
    private boolean shared;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected SessionFeedback() {
    }

    public SessionFeedback(UUID sessionId, UUID hostId, UUID userId) {
        this.sessionId = sessionId;
        this.hostId = hostId;
        this.userId = userId;
    }

    public void rate(String firstName, int rating, String comment, boolean shared) {
        this.firstName = firstName;
        this.rating = rating;
        this.comment = comment;
        this.shared = shared && comment != null;
    }

    public UUID getId() { return id; }
    public UUID getSessionId() { return sessionId; }
    public UUID getHostId() { return hostId; }
    public UUID getUserId() { return userId; }
    public String getFirstName() { return firstName; }
    public int getRating() { return rating; }
    public String getComment() { return comment; }
    public boolean isShared() { return shared; }
    public Instant getCreatedAt() { return createdAt; }
}

package com.gummi.learning.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** The host's follow-up to everyone who had a seat: slides, homework, links. Private to them. */
@Entity
@Table(name = "session_notes")
public class SessionNote {

    @Id
    private UUID sessionId;

    @Column(nullable = false, length = 1500)
    private String body;

    @Column(nullable = false)
    private Instant sentAt = Instant.now();

    private Instant editedAt;

    protected SessionNote() {
    }

    public SessionNote(UUID sessionId, String body) {
        this.sessionId = sessionId;
        this.body = body;
    }

    public void edit(String body) {
        this.body = body;
        this.editedAt = Instant.now();
    }

    public UUID getSessionId() { return sessionId; }
    public String getBody() { return body; }
    public Instant getSentAt() { return sentAt; }
    public Instant getEditedAt() { return editedAt; }
}

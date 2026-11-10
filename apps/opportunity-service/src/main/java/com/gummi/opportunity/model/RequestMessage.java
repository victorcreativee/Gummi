package com.gummi.opportunity.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** One message in a request's private thread. */
@Entity
@Table(name = "request_messages")
public class RequestMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID requestId;

    @Column(nullable = false)
    private UUID authorId;

    @Column(nullable = false, length = 120)
    private String authorName;

    @Column(nullable = false, length = 1500)
    private String body;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected RequestMessage() {
    }

    public RequestMessage(UUID requestId, UUID authorId, String authorName, String body) {
        this.requestId = requestId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.body = body.trim();
    }

    public UUID getId() {
        return id;
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getBody() {
        return body;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

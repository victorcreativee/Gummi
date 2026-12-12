package com.gummi.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A note to the team: progress, a question, a decision. Only the team sees it. */
@Entity
@Table(name = "project_updates", indexes = @Index(columnList = "projectId"))
public class ProjectUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID projectId;

    @Column(nullable = false)
    private UUID authorId;

    @Column(nullable = false, length = 120)
    private String authorName;

    @Column(nullable = false, length = 2000)
    private String body;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected ProjectUpdate() {
    }

    public ProjectUpdate(UUID projectId, UUID authorId, String authorName, String body) {
        this.projectId = projectId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.body = body;
    }

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public UUID getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}

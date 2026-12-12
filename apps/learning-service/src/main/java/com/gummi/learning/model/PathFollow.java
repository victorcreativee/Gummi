package com.gummi.learning.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Someone following a path. */
@Entity
@Table(name = "learning_path_follows", uniqueConstraints = @UniqueConstraint(columnNames = {"pathId", "userId"}))
public class PathFollow {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID pathId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private Instant startedAt = Instant.now();

    protected PathFollow() {
    }

    public PathFollow(UUID pathId, UUID userId) {
        this.pathId = pathId;
        this.userId = userId;
    }

    public UUID getPathId() { return pathId; }
    public UUID getUserId() { return userId; }
    public Instant getStartedAt() { return startedAt; }
}

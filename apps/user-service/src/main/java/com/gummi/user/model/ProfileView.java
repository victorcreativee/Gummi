package com.gummi.user.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A signed-in person looking at someone's profile or proof. One row per viewer, page and day,
 * so refreshing doesn't inflate anything. The owner only ever sees counts by role, never who.
 */
@Entity
@Table(name = "profile_views",
        uniqueConstraints = @UniqueConstraint(columnNames = {"ownerId", "viewerId", "kind", "objectId", "day"}),
        indexes = @Index(columnList = "ownerId, day"))
public class ProfileView {

    public static final String PROFILE = "PROFILE";
    public static final String PROOF = "PROOF";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID ownerId;

    @Column(nullable = false)
    private UUID viewerId;

    @Column(nullable = false, length = 20)
    private String viewerRole;

    /** PROFILE or PROOF. */
    @Column(nullable = false, length = 10)
    private String kind;

    /** The proof, or the owner themself for a profile view. */
    @Column(nullable = false)
    private UUID objectId;

    @Column(nullable = false)
    private LocalDate day;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected ProfileView() {
    }

    public ProfileView(UUID ownerId, UUID viewerId, String viewerRole, String kind, UUID objectId, LocalDate day) {
        this.ownerId = ownerId;
        this.viewerId = viewerId;
        this.viewerRole = viewerRole;
        this.kind = kind;
        this.objectId = objectId;
        this.day = day;
    }

    public UUID getOwnerId() { return ownerId; }
    public UUID getViewerId() { return viewerId; }
    public String getViewerRole() { return viewerRole; }
    public String getKind() { return kind; }
    public UUID getObjectId() { return objectId; }
    public LocalDate getDay() { return day; }
}

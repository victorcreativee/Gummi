package com.gummi.user.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "community_members", uniqueConstraints = @UniqueConstraint(columnNames = {"communityId", "userId"}))
public class CommunityMember {

    public enum Status { REQUESTED, ACTIVE }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID communityId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(nullable = false)
    private Instant joinedAt = Instant.now();

    protected CommunityMember() {
    }

    public CommunityMember(UUID communityId, UUID userId, String name, Status status) {
        this.communityId = communityId;
        this.userId = userId;
        this.name = name;
        this.status = status;
    }

    /** Helps the owner run the community. Null on rows from before moderators existed. */
    private Boolean moderator;

    public boolean isModerator() {
        return Boolean.TRUE.equals(moderator);
    }

    public void setModerator(boolean moderator) {
        this.moderator = moderator;
    }

    public void approve() {
        this.status = Status.ACTIVE;
        this.joinedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCommunityId() { return communityId; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public Status getStatus() { return status; }
    public Instant getJoinedAt() { return joinedAt; }
}

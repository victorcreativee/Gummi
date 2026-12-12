package com.gummi.user.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Someone removed from a community and kept out of it. Only its owner and moderators see this. */
@Entity
@Table(name = "community_bans", uniqueConstraints = @UniqueConstraint(columnNames = {"communityId", "userId"}))
public class CommunityBan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID communityId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private UUID bannedBy;

    @Column(nullable = false)
    private Instant bannedAt = Instant.now();

    protected CommunityBan() {
    }

    public CommunityBan(UUID communityId, UUID userId, String name, UUID bannedBy) {
        this.communityId = communityId;
        this.userId = userId;
        this.name = name;
        this.bannedBy = bannedBy;
    }

    public UUID getCommunityId() { return communityId; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public Instant getBannedAt() { return bannedAt; }
}

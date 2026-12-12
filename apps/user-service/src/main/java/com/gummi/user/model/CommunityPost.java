package com.gummi.user.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A post in a community, or a reply to one when parentId is set. */
@Entity
@Table(name = "community_posts", indexes = @Index(columnList = "communityId, createdAt"))
public class CommunityPost {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID communityId;

    private UUID parentId;

    @Column(nullable = false)
    private UUID authorId;

    @Column(nullable = false, length = 120)
    private String authorName;

    @Column(nullable = false, length = 2000)
    private String body;

    @Column(length = 500)
    private String link;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean removed;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected CommunityPost() {
    }

    public CommunityPost(UUID communityId, UUID parentId, UUID authorId, String authorName, String body, String link) {
        this.communityId = communityId;
        this.parentId = parentId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.body = body;
        this.link = link;
    }

    /** Pinned posts show first. Null when not pinned. */
    private Instant pinnedAt;

    public Instant getPinnedAt() {
        return pinnedAt;
    }

    public void pin(boolean pinned) {
        this.pinnedAt = pinned ? Instant.now() : null;
    }

    public void remove() {
        this.pinnedAt = null;
        this.removed = true;
    }

    public UUID getId() { return id; }
    public UUID getCommunityId() { return communityId; }
    public UUID getParentId() { return parentId; }
    public UUID getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public String getBody() { return body; }
    public String getLink() { return link; }
    public boolean isRemoved() { return removed; }
    public Instant getCreatedAt() { return createdAt; }
}

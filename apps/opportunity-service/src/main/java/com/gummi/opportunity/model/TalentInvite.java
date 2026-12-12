package com.gummi.opportunity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A poster asking someone they found to apply. Once per person per opportunity. */
@Entity
@Table(name = "talent_invites", uniqueConstraints = @UniqueConstraint(columnNames = {"opportunityId", "userId"}))
public class TalentInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID opportunityId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID posterId;

    @Column(nullable = false)
    private Instant sentAt = Instant.now();

    protected TalentInvite() {
    }

    public TalentInvite(UUID opportunityId, UUID userId, UUID posterId) {
        this.opportunityId = opportunityId;
        this.userId = userId;
        this.posterId = posterId;
    }

    public UUID getId() { return id; }
    public UUID getOpportunityId() { return opportunityId; }
    public UUID getUserId() { return userId; }
    public UUID getPosterId() { return posterId; }
    public Instant getSentAt() { return sentAt; }
}

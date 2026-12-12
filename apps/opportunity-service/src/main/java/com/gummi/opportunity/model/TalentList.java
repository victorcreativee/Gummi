package com.gummi.opportunity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A poster's private shortlist of people they found in talent search. */
@Entity
@Table(name = "talent_lists", uniqueConstraints = @UniqueConstraint(columnNames = {"ownerId", "name"}))
public class TalentList {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected TalentList() {
    }

    public TalentList(UUID ownerId, String name) {
        this.ownerId = ownerId;
        this.name = name;
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public Instant getCreatedAt() { return createdAt; }
}

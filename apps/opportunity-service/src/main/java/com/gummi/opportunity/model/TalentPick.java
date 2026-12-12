package com.gummi.opportunity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** One person on a shortlist, with the poster's own note about why. */
@Entity
@Table(name = "talent_picks", uniqueConstraints = @UniqueConstraint(columnNames = {"listId", "userId"}))
public class TalentPick {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID listId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String note;

    @Column(nullable = false)
    private Instant addedAt = Instant.now();

    protected TalentPick() {
    }

    public TalentPick(UUID listId, UUID userId) {
        this.listId = listId;
        this.userId = userId;
    }

    public void describe(String name, String note) {
        this.name = name;
        this.note = note;
    }

    public UUID getId() { return id; }
    public UUID getListId() { return listId; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public String getNote() { return note; }
    public Instant getAddedAt() { return addedAt; }
}

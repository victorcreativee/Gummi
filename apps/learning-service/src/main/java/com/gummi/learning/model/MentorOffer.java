package com.gummi.learning.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** An Expert or Professional offering to guide new members in one field, for a few people at a time. */
@Entity
@Table(name = "learning_mentor_offers", uniqueConstraints = @UniqueConstraint(columnNames = {"mentorId", "career"}))
public class MentorOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID mentorId;

    @Column(length = 120)
    private String mentorName;

    @Column(length = 20)
    private String mentorRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Column(nullable = false, length = 600)
    private String about;

    @Column(nullable = false)
    private int spots;

    @Column(nullable = false)
    private boolean open = true;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant updatedAt = Instant.now();

    protected MentorOffer() {
    }

    public MentorOffer(UUID mentorId, CareerCategory career) {
        this.mentorId = mentorId;
        this.career = career;
    }

    public void describe(String mentorName, String mentorRole, String about, int spots, boolean open) {
        this.mentorName = mentorName;
        this.mentorRole = mentorRole;
        this.about = about.trim();
        this.spots = spots;
        this.open = open;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getMentorId() { return mentorId; }
    public String getMentorName() { return mentorName; }
    public String getMentorRole() { return mentorRole; }
    public CareerCategory getCareer() { return career; }
    public String getAbout() { return about; }
    public int getSpots() { return spots; }
    public boolean isOpen() { return open; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

package com.gummi.learning.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** An Expert's ordered route through a career: what to do, in what order, to get good at it. */
@Entity
@Table(name = "learning_paths")
public class LearningPath {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 600)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Column(nullable = false)
    private UUID creatorId;

    @Column(length = 120)
    private String creatorName;

    @Column(nullable = false)
    private boolean published;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant updatedAt = Instant.now();

    @Transient
    private int stepCount;

    @Transient
    private int followerCount;

    protected LearningPath() {
    }

    public LearningPath(UUID creatorId, String creatorName) {
        this.creatorId = creatorId;
        this.creatorName = creatorName;
    }

    public void describe(String title, String summary, CareerCategory career) {
        this.title = title.trim();
        this.summary = summary.trim();
        this.career = career;
        this.updatedAt = Instant.now();
    }

    public void setPublished(boolean published) {
        this.published = published;
        this.updatedAt = Instant.now();
    }

    public void setCreatorName(String creatorName) {
        this.creatorName = creatorName;
    }

    public LearningPath withCounts(int steps, int followers) {
        this.stepCount = steps;
        this.followerCount = followers;
        return this;
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public CareerCategory getCareer() { return career; }
    public UUID getCreatorId() { return creatorId; }
    public String getCreatorName() { return creatorName; }
    public boolean isPublished() { return published; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public int getStepCount() { return stepCount; }
    public int getFollowerCount() { return followerCount; }
}

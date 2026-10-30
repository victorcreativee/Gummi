package com.gummi.proof.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A practical task set by an Expert or Organization. Submissions are proofs. */
@Entity
@Table(name = "challenges")
public class Challenge {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 2000)
    private String brief;

    @Column(nullable = false, length = 1200)
    private String deliverables;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private CareerCategory careerCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ChallengeLevel level;

    /** Last day submissions are accepted. No deadline means always open. */
    private LocalDate deadline;

    @Column(nullable = false)
    private UUID creatorId;

    @Column(nullable = false, length = 120)
    private String creatorName;

    @Column(nullable = false, length = 20)
    private String creatorRole;

    @Column(nullable = false, columnDefinition = "integer not null default 0")
    private Integer submissionCount = 0;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title.trim();
    }

    public String getBrief() {
        return brief;
    }

    public void setBrief(String brief) {
        this.brief = brief.trim();
    }

    public String getDeliverables() {
        return deliverables;
    }

    public void setDeliverables(String deliverables) {
        this.deliverables = deliverables.trim();
    }

    public CareerCategory getCareerCategory() {
        return careerCategory;
    }

    public void setCareerCategory(CareerCategory careerCategory) {
        this.careerCategory = careerCategory;
    }

    public ChallengeLevel getLevel() {
        return level;
    }

    public void setLevel(ChallengeLevel level) {
        this.level = level;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public UUID getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(UUID creatorId) {
        this.creatorId = creatorId;
    }

    public String getCreatorName() {
        return creatorName;
    }

    public void setCreatorName(String creatorName) {
        this.creatorName = creatorName;
    }

    public String getCreatorRole() {
        return creatorRole;
    }

    public void setCreatorRole(String creatorRole) {
        this.creatorRole = creatorRole;
    }

    public Integer getSubmissionCount() {
        return submissionCount;
    }

    public void recordSubmission() {
        this.submissionCount = submissionCount + 1;
    }

    public void releaseSubmission() {
        this.submissionCount = Math.max(0, submissionCount - 1);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @JsonProperty("open")
    public boolean isOpen() {
        return deadline == null || !LocalDate.now().isAfter(deadline);
    }
}

package com.gummi.proof.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Feedback from a Member or Expert on someone else's proof. One per reviewer per proof. */
@Entity
@Table(
        name = "proof_reviews",
        uniqueConstraints = @UniqueConstraint(columnNames = {"proofId", "reviewerId"})
)
public class ProofReview {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID proofId;

    @Column(nullable = false)
    private UUID reviewerId;

    @Column(nullable = false, length = 120)
    private String reviewerName;

    @Column(nullable = false, length = 40)
    private String reviewerRole;

    @Column(nullable = false)
    private Integer quality;

    @Column(nullable = false)
    private Integer execution;

    @Column(nullable = false)
    private Integer originality;

    @Column(nullable = false, length = 1500)
    private String strengths;

    @Column(length = 1500)
    private String suggestions;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() {
        return id;
    }

    public UUID getProofId() {
        return proofId;
    }

    public void setProofId(UUID proofId) {
        this.proofId = proofId;
    }

    public UUID getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(UUID reviewerId) {
        this.reviewerId = reviewerId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public String getReviewerRole() {
        return reviewerRole;
    }

    public void setReviewerRole(String reviewerRole) {
        this.reviewerRole = reviewerRole;
    }

    public Integer getQuality() {
        return quality;
    }

    public void setQuality(Integer quality) {
        this.quality = quality;
    }

    public Integer getExecution() {
        return execution;
    }

    public void setExecution(Integer execution) {
        this.execution = execution;
    }

    public Integer getOriginality() {
        return originality;
    }

    public void setOriginality(Integer originality) {
        this.originality = originality;
    }

    public String getStrengths() {
        return strengths;
    }

    public void setStrengths(String strengths) {
        this.strengths = strengths;
    }

    public String getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(String suggestions) {
        this.suggestions = suggestions;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isExpert() {
        return "EXPERT".equals(reviewerRole);
    }
}

package com.gummi.opportunity.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gummi.opportunity.dto.TrustSnapshot;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "opportunities")
public class Opportunity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OpportunityType type;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 3000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private CareerCategory careerCategory;

    /** Free text, e.g. "Kigali" or "Remote". */
    @Column(length = 120)
    private String location;

    /** Free text, e.g. "$400 / month" or "Up to $5,000 grant". */
    @Column(length = 120)
    private String compensation;

    /** Verified proofs an applicant needs. */
    @Column(nullable = false)
    private Integer minVerifiedProofs = 0;

    /** Average teammate rating an applicant needs, or null for none. */
    private Double minCollaborationScore;

    /** Last day applications are accepted. */
    private LocalDate closesOn;

    @Column(nullable = false)
    private boolean closed = false;

    @Column(nullable = false)
    private UUID posterId;

    @Column(nullable = false, length = 120)
    private String posterName;

    @Column(nullable = false, length = 20)
    private String posterRole;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Transient
    private int applicationCount;

    public UUID getId() {
        return id;
    }

    public OpportunityType getType() {
        return type;
    }

    public void setType(OpportunityType type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description.trim();
    }

    public CareerCategory getCareerCategory() {
        return careerCategory;
    }

    public void setCareerCategory(CareerCategory careerCategory) {
        this.careerCategory = careerCategory;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = blankToNull(location);
    }

    public String getCompensation() {
        return compensation;
    }

    public void setCompensation(String compensation) {
        this.compensation = blankToNull(compensation);
    }

    public Integer getMinVerifiedProofs() {
        return minVerifiedProofs;
    }

    public void setMinVerifiedProofs(Integer minVerifiedProofs) {
        this.minVerifiedProofs = minVerifiedProofs == null ? 0 : minVerifiedProofs;
    }

    public Double getMinCollaborationScore() {
        return minCollaborationScore;
    }

    public void setMinCollaborationScore(Double minCollaborationScore) {
        this.minCollaborationScore = minCollaborationScore;
    }

    public LocalDate getClosesOn() {
        return closesOn;
    }

    public void setClosesOn(LocalDate closesOn) {
        this.closesOn = closesOn;
    }

    public boolean isClosed() {
        return closed;
    }

    public void close() {
        this.closed = true;
    }

    public UUID getPosterId() {
        return posterId;
    }

    public void setPosterId(UUID posterId) {
        this.posterId = posterId;
    }

    public String getPosterName() {
        return posterName;
    }

    public void setPosterName(String posterName) {
        this.posterName = posterName;
    }

    public String getPosterRole() {
        return posterRole;
    }

    public void setPosterRole(String posterRole) {
        this.posterRole = posterRole;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public int getApplicationCount() {
        return applicationCount;
    }

    public Opportunity withApplicationCount(int applicationCount) {
        this.applicationCount = applicationCount;
        return this;
    }

    /** Open until the poster closes it or its last day passes. */
    @JsonProperty("open")
    public boolean isOpen() {
        return !closed && (closesOn == null || !LocalDate.now().isAfter(closesOn));
    }

    /** What this person still lacks to apply; empty when they qualify. */
    public List<String> missingFor(TrustSnapshot trust) {
        List<String> missing = new ArrayList<>();
        int proofsShort = minVerifiedProofs - trust.verifiedProofs();
        if (proofsShort > 0) {
            missing.add(proofsShort == 1 ? "1 more verified proof" : proofsShort + " more verified proofs");
        }
        if (minCollaborationScore != null) {
            if (trust.collaborationScore() == null) {
                missing.add("teammate ratings from a completed project");
            } else if (trust.collaborationScore() < minCollaborationScore) {
                missing.add("a collaboration score of " + minCollaborationScore + " or more");
            }
        }
        return missing;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

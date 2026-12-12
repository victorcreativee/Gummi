package com.gummi.proof.model;

import com.gummi.proof.service.VerificationPolicy;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "proof_submissions")
public class ProofSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    /** Copied from the owner's login when the proof is created. */
    @Column(length = 120)
    private String ownerName;

    /** Set when this proof answers a challenge. */
    private UUID challengeId;

    /** Taken down by Gummi after a report. It stays stored, but nobody sees it or counts it. */
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean removed;

    @Column(length = 300)
    private String removedReason;

    /** Another member's proof this one looks like, for reviewers to check. */
    private UUID duplicateOfProofId;

    /** SAME_LINK or SIMILAR_TEXT; see DuplicateCheck. */
    @Column(length = 20)
    private String duplicateReason;

    /** The owner's side of it, while their proof is flagged. */
    @Column(length = 600)
    private String duplicateNote;

    /** A proof an admin compared this one with and found it isn't a copy of, so it's never flagged against it again. */
    private UUID duplicateClearedOf;

    @Column(nullable = false, length = 160)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private CareerCategory careerCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private ProofType proofType;

    @Column(nullable = false, length = 1200)
    private String description;
    @Column(length = 1200)
    private String challenge;

    @Column(length = 1600)
    private String process;

    @Column(length = 1200)
    private String outcome;

    @Column(length = 500)
    private String proofLink;

    @Column(length = 500)
    private String mediaUrl;

    @Column(length = 500)
    private String toolsUsed;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ProofStatus status = ProofStatus.SUBMITTED;

    @Column(nullable = false)
    private Integer verificationScore = 0;
    
    @Column(length = 40)
    private String reviewStatus = "PENDING_REVIEW";

    @Column(length = 1000)
    private String reviewNotes;

    private UUID reviewedBy;

    private Instant reviewedAt;

    @Column(nullable = false, columnDefinition = "integer not null default 0")
    private Integer reviewCount = 0;
    public String getReviewStatus() {
        return reviewStatus;
    }
    
    public String getReviewNotes() {
        return reviewNotes;
    }
    
    public UUID getReviewedBy() {
        return reviewedBy;
    }
    
    public Instant getReviewedAt() {
        return reviewedAt;
    }

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant updatedAt = Instant.now();

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = clean(ownerName);
    }

    public UUID getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(UUID challengeId) {
        this.challengeId = challengeId;
    }

    public UUID getDuplicateOfProofId() {
        return duplicateOfProofId;
    }

    public String getDuplicateReason() {
        return duplicateReason;
    }

    public void flagDuplicateOf(UUID proofId, String reason) {
        if (proofId == null || !proofId.equals(this.duplicateOfProofId)) this.duplicateNote = null;
        this.duplicateOfProofId = proofId;
        this.duplicateReason = reason;
    }

    public String getDuplicateNote() {
        return duplicateNote;
    }

    public void explainDuplicate(String note) {
        this.duplicateNote = note;
        touch();
    }

    public UUID getDuplicateClearedOf() {
        return duplicateClearedOf;
    }

    /** An admin compared the two and it isn't a copy. */
    public void clearDuplicate() {
        this.duplicateClearedOf = this.duplicateOfProofId;
        this.duplicateOfProofId = null;
        this.duplicateReason = null;
        this.duplicateNote = null;
        touch();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = clean(title);
    }

    public CareerCategory getCareerCategory() {
        return careerCategory;
    }

    public void setCareerCategory(CareerCategory careerCategory) {
        this.careerCategory = careerCategory;
    }

    public ProofType getProofType() {
        return proofType;
    }

    public void setProofType(ProofType proofType) {
        this.proofType = proofType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = clean(description);
    }
    public String getChallenge() {
        return challenge;
    }
    
    public void setChallenge(String challenge) {
        this.challenge = clean(challenge);
    }
    
    public String getProcess() {
        return process;
    }
    
    public void setProcess(String process) {
        this.process = clean(process);
    }
    
    public String getOutcome() {
        return outcome;
    }
    
    public void setOutcome(String outcome) {
        this.outcome = clean(outcome);
    }

    public String getProofLink() {
        return proofLink;
    }

    public void setProofLink(String proofLink) {
        this.proofLink = clean(proofLink);
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public void setMediaUrl(String mediaUrl) {
        this.mediaUrl = clean(mediaUrl);
    }

    public String getToolsUsed() {
        return toolsUsed;
    }

    public void setToolsUsed(String toolsUsed) {
        this.toolsUsed = clean(toolsUsed);
    }

    public ProofStatus getStatus() {
        return status;
    }

    public Integer getVerificationScore() {
        return verificationScore;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Integer getReviewCount() {
        return reviewCount;
    }

    /** Recomputed from all reviews each time a new one arrives. */
    public void applyVerdict(VerificationPolicy.Verdict verdict, int reviewCount, UUID lastReviewerId, Instant lastReviewedAt) {
        // A suspected copy can't be verified until an admin has compared it with the other proof.
        if (duplicateOfProofId != null && VerificationPolicy.VERIFIED.equals(verdict.reviewStatus())) {
            verdict = new VerificationPolicy.Verdict(verdict.score(), VerificationPolicy.IN_REVIEW, ProofStatus.UNDER_REVIEW);
        }
        this.verificationScore = verdict.score();
        this.reviewStatus = verdict.reviewStatus();
        this.status = verdict.status();
        this.reviewCount = reviewCount;
        this.reviewedBy = lastReviewerId;
        this.reviewedAt = lastReviewedAt;
        touch();
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    private String clean(String value) {
        return value == null ? null : value.trim();
    }

    public boolean isRemoved() {
        return removed;
    }

    public void remove(String reason) {
        this.removed = true;
        this.removedReason = reason;
    }
}

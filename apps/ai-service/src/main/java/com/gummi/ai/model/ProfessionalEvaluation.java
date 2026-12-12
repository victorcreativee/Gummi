package com.gummi.ai.model;

import jakarta.persistence.*;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * One person's way to Professional in one career. Three checks, all needed: the write-ups explain
 * real work, the work is theirs, and they can do the job under test. Once earned, it stays.
 */
@Entity
@Table(name = "professional_evaluations", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "career"}))
public class ProfessionalEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentStatus status;

    /** Hash of the work read, so unchanged work is never paid for twice. */
    @Column(length = 64)
    private String fingerprint;

    @Column(columnDefinition = "text")
    private String reading;

    @Column(length = 60)
    private String model;

    @Column(length = 300)
    private String error;

    @Column(nullable = false)
    private boolean professional;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean writeUpPassed;

    /** Private to the person, until it's on their work's public page. */
    @Column(length = 20)
    private String ownershipCode;

    @Column(length = 500)
    private String ownershipLink;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean ownershipVerified;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean testPassed;

    /** Set when Gummi took the status back, for example after work was shown to be fake. */
    private Instant revokedAt;

    @Column(length = 300)
    private String revokedReason;

    /** Out of 100. Kept private: it's for tuning the evaluator, and a visible number invites gaming it. */
    private Integer score;

    /** Every signal behind the decision, so a future model can be trained on real cases. */
    @Column(columnDefinition = "text")
    private String signals;

    /** When all three checks were first met: time at the standard counts towards Expert. */
    private Instant professionalAt;

    private Instant requestedAt;

    private Instant completedAt;

    protected ProfessionalEvaluation() {
    }

    public ProfessionalEvaluation(UUID userId, CareerCategory career) {
        this.userId = userId;
        this.career = career;
    }

    public void start(String fingerprint) {
        this.status = AssessmentStatus.PENDING;
        this.fingerprint = fingerprint;
        this.error = null;
        this.requestedAt = Instant.now();
    }

    public void complete(ProfessionalDecision decision, String reading, String model, int score, String signals) {
        this.status = AssessmentStatus.READY;
        this.writeUpPassed = decision == ProfessionalDecision.PROFESSIONAL;
        this.reading = reading;
        this.model = model;
        this.score = score;
        this.signals = signals;
        this.completedAt = Instant.now();
    }

    public void issueOwnershipCode(String code, String link) {
        this.ownershipCode = code;
        this.ownershipLink = link;
        this.ownershipVerified = false;
    }

    public void confirmOwnership() {
        this.ownershipVerified = true;
        settle();
    }

    public void passTest() {
        this.testPassed = true;
        settle();
    }

    /** A revoked career stays closed: getting it back would mean asking Gummi, not passing again. */
    public void revoke(String reason) {
        this.professional = false;
        this.writeUpPassed = false;
        this.ownershipVerified = false;
        this.testPassed = false;
        this.revokedAt = Instant.now();
        this.revokedReason = reason;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public String getRevokedReason() {
        return revokedReason;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Integer getScore() {
        return score;
    }

    public String getModel() {
        return model;
    }

    private void settle() {
        if (isRevoked()) return;
        this.professional = writeUpPassed && ownershipVerified && testPassed;
        if (professional && professionalAt == null) this.professionalAt = Instant.now();
    }

    public void fail(String error) {
        this.status = AssessmentStatus.FAILED;
        this.error = error == null ? null : error.substring(0, Math.min(error.length(), 300));
        this.completedAt = Instant.now();
    }

    public boolean isRunning(Duration patience) {
        return status == AssessmentStatus.PENDING && requestedAt.isAfter(Instant.now().minus(patience));
    }

    /** After a "not yet", when the next attempt opens. Null if nothing is holding one back. */
    public Instant tryAgainFrom(Duration wait) {
        return status == AssessmentStatus.READY && !writeUpPassed ? completedAt.plus(wait) : null;
    }

    public boolean hasRead(String evidence) {
        return status == AssessmentStatus.READY && evidence.equals(fingerprint);
    }

    public UUID getId() {
        return id;
    }

    public String getSignals() {
        return signals;
    }

    public UUID getUserId() {
        return userId;
    }

    public CareerCategory getCareer() {
        return career;
    }

    public AssessmentStatus getStatus() {
        return status;
    }

    public String getReading() {
        return reading;
    }

    public Instant getProfessionalAt() {
        return professionalAt;
    }

    public boolean isWriteUpPassed() {
        return writeUpPassed;
    }

    public String getOwnershipCode() {
        return ownershipCode;
    }

    public String getOwnershipLink() {
        return ownershipLink;
    }

    public boolean isOwnershipVerified() {
        return ownershipVerified;
    }

    public boolean isTestPassed() {
        return testPassed;
    }

    public boolean isProfessional() {
        return professional;
    }
}

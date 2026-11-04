package com.gummi.ai.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** The AI's written view of how someone's work shows their skills. Private to them; it never sets a level. */
@Entity
@Table(name = "skill_evaluations")
public class SkillEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentStatus status;

    /** Hash of the evidence read, so unchanged work is never paid for twice. */
    @Column(length = 64)
    private String fingerprint;

    @Column(columnDefinition = "text")
    private String reading;

    @Column(length = 60)
    private String model;

    @Column(length = 300)
    private String error;

    private Instant requestedAt;

    private Instant completedAt;

    protected SkillEvaluation() {
    }

    public SkillEvaluation(UUID userId) {
        this.userId = userId;
    }

    public void start(String fingerprint) {
        this.status = AssessmentStatus.PENDING;
        this.fingerprint = fingerprint;
        this.error = null;
        this.requestedAt = Instant.now();
    }

    public void complete(String reading, String model) {
        this.status = AssessmentStatus.READY;
        this.reading = reading;
        this.model = model;
        this.completedAt = Instant.now();
    }

    public void fail(String error) {
        this.status = AssessmentStatus.FAILED;
        this.error = error == null ? null : error.substring(0, Math.min(error.length(), 300));
        this.completedAt = Instant.now();
    }

    public boolean isRunning(Duration patience) {
        return status == AssessmentStatus.PENDING && requestedAt.isAfter(Instant.now().minus(patience));
    }

    public boolean isCurrentFor(String evidence) {
        return status == AssessmentStatus.READY && evidence.equals(fingerprint);
    }

    public UUID getUserId() {
        return userId;
    }

    public AssessmentStatus getStatus() {
        return status;
    }

    @JsonIgnore
    public String getFingerprint() {
        return fingerprint;
    }

    public String getReading() {
        return reading;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}

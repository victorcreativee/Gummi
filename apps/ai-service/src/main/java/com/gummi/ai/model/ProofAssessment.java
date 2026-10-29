package com.gummi.ai.model;

import com.gummi.ai.dto.FirstRead;
import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** An AI first read of a proof, for reviewers. It never changes verification. */
@Entity
@Table(name = "proof_assessments")
public class ProofAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID proofId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AssessmentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private EvidenceStrength evidence;

    @Column(length = 1500)
    private String summary;

    @Column(length = 1500)
    private String strengths;

    @Column(length = 1500)
    private String gaps;

    @Column(length = 1500)
    private String reviewerChecks;

    @Column(length = 60)
    private String model;

    @Column(length = 300)
    private String error;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    /** When the current attempt started. */
    private Instant requestedAt = Instant.now();

    private Instant completedAt;

    protected ProofAssessment() {
    }

    public ProofAssessment(UUID proofId, AssessmentStatus status) {
        this.proofId = proofId;
        this.status = status;
    }

    public void complete(FirstRead read, String model) {
        this.status = AssessmentStatus.READY;
        this.evidence = read.evidence();
        this.summary = read.summary();
        this.strengths = join(read.strengths());
        this.gaps = join(read.gaps());
        this.reviewerChecks = join(read.reviewerChecks());
        this.model = model;
        this.error = null;
        this.completedAt = Instant.now();
    }

    public void fail(String error) {
        this.status = AssessmentStatus.FAILED;
        this.error = error == null ? null : error.substring(0, Math.min(error.length(), 300));
        this.completedAt = Instant.now();
    }

    public void start() {
        this.status = AssessmentStatus.PENDING;
        this.error = null;
        this.requestedAt = Instant.now();
        this.completedAt = null;
    }

    public void unavailable() {
        this.status = AssessmentStatus.UNAVAILABLE;
        this.completedAt = Instant.now();
    }

    /** Ready, or still running and not abandoned (a restart can strand a pending read). */
    public boolean isSettledOrRunning(Duration patience) {
        return status == AssessmentStatus.READY
                || status == AssessmentStatus.PENDING && requestedAt.plus(patience).isAfter(Instant.now());
    }

    public UUID getProofId() {
        return proofId;
    }

    public AssessmentStatus getStatus() {
        return status;
    }

    public EvidenceStrength getEvidence() {
        return evidence;
    }

    public String getSummary() {
        return summary;
    }

    public List<String> getStrengths() {
        return split(strengths);
    }

    public List<String> getGaps() {
        return split(gaps);
    }

    public List<String> getReviewerChecks() {
        return split(reviewerChecks);
    }

    public String getModel() {
        return model;
    }

    public String getError() {
        return error;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    // Items are single sentences, so a newline is a safe separator.
    private static String join(List<String> items) {
        if (items == null) return null;
        String joined = String.join("\n", items.stream()
                .map(item -> item.replace('\n', ' ').trim())
                .filter(item -> !item.isEmpty())
                .limit(3)
                .toList());
        return joined.length() > 1500 ? joined.substring(0, 1500) : joined;
    }

    private static List<String> split(String value) {
        return value == null || value.isBlank() ? List.of() : Arrays.asList(value.split("\n"));
    }
}

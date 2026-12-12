package com.gummi.learning.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** The proof someone linked to a PROOF step. Other step kinds are worked out from their activity. */
@Entity
@Table(name = "learning_step_evidence", uniqueConstraints = @UniqueConstraint(columnNames = {"stepId", "userId"}))
public class StepEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID stepId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID proofId;

    @Column(nullable = false)
    private Instant linkedAt = Instant.now();

    protected StepEvidence() {
    }

    public StepEvidence(UUID stepId, UUID userId, UUID proofId) {
        this.stepId = stepId;
        this.userId = userId;
        this.proofId = proofId;
    }

    public void relink(UUID proofId) {
        this.proofId = proofId;
        this.linkedAt = Instant.now();
    }

    public UUID getStepId() { return stepId; }
    public UUID getUserId() { return userId; }
    public UUID getProofId() { return proofId; }
}

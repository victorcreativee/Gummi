package com.gummi.ai.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** One Expert's own decision on one evaluation: the example a career's model learns from. */
@Entity
@Table(name = "evaluator_labels", uniqueConstraints = @UniqueConstraint(columnNames = {"evaluationId", "expertId"}))
public class EvaluatorLabel {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID evaluationId;

    @Column(nullable = false)
    private UUID expertId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProfessionalDecision decision;

    /** What the evaluator had decided, to measure a new model against. */
    @Column(nullable = false)
    private boolean evaluatorPassed;

    /** The signals as they were, because a later evaluation replaces the original. */
    @Column(nullable = false, columnDefinition = "text")
    private String signals;

    @Column(length = 500)
    private String note;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected EvaluatorLabel() {
    }

    public EvaluatorLabel(UUID evaluationId, UUID expertId, CareerCategory career, ProfessionalDecision decision,
                          boolean evaluatorPassed, String signals, String note) {
        this.evaluationId = evaluationId;
        this.expertId = expertId;
        this.career = career;
        this.decision = decision;
        this.evaluatorPassed = evaluatorPassed;
        this.signals = signals;
        this.note = note;
    }

    public ProfessionalDecision getDecision() {
        return decision;
    }

    public boolean isEvaluatorPassed() {
        return evaluatorPassed;
    }

    public String getSignals() {
        return signals;
    }
}

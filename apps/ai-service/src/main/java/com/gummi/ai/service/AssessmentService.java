package com.gummi.ai.service;

import com.gummi.ai.model.AssessmentStatus;
import com.gummi.ai.model.ProofAssessment;
import com.gummi.ai.repository.ProofAssessmentRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
public class AssessmentService {

    /** How long a pending read may run before a new request starts it again. */
    private static final Duration PATIENCE = Duration.ofMinutes(5);

    private final ProofAssessmentRepository assessments;
    private final ProofReader reader;
    private final AssessmentRunner runner;

    public AssessmentService(ProofAssessmentRepository assessments, ProofReader reader, AssessmentRunner runner) {
        this.assessments = assessments;
        this.reader = reader;
        this.runner = runner;
    }

    /**
     * Starts a first read, or retries one that failed, was skipped, or was abandoned.
     * {@code refresh} replaces a ready read, after the proof was edited.
     */
    public ProofAssessment request(UUID proofId, boolean refresh) {
        Optional<ProofAssessment> existing = assessments.findByProofId(proofId);
        if (existing.isPresent() && !refresh && existing.get().isSettledOrRunning(PATIENCE)) {
            return existing.get();
        }

        ProofAssessment assessment = existing.orElseGet(() -> new ProofAssessment(proofId, AssessmentStatus.PENDING));
        if (!reader.isConfigured()) {
            assessment.unavailable();
            return assessments.save(assessment);
        }

        assessment.start();
        ProofAssessment saved = assessments.save(assessment);
        runner.run(proofId);
        return saved;
    }

    public Optional<ProofAssessment> get(UUID proofId) {
        return assessments.findByProofId(proofId);
    }
}

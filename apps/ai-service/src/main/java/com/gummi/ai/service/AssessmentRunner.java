package com.gummi.ai.service;

import com.anthropic.errors.AnthropicServiceException;
import com.gummi.ai.model.ProofAssessment;
import com.gummi.ai.repository.ProofAssessmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/** Runs first reads off the request thread, so submitting a proof never waits on the model. */
@Component
public class AssessmentRunner {

    private static final Logger log = LoggerFactory.getLogger(AssessmentRunner.class);

    private final ProofAssessmentRepository assessments;
    private final ProofClient proofs;
    private final ProofReader reader;

    public AssessmentRunner(ProofAssessmentRepository assessments, ProofClient proofs, ProofReader reader) {
        this.assessments = assessments;
        this.proofs = proofs;
        this.reader = reader;
    }

    @Async
    public void run(UUID proofId) {
        ProofAssessment assessment = assessments.findByProofId(proofId).orElseThrow();
        try {
            Map<String, Object> proof = proofs.proof(proofId);
            Object challengeId = proof.get("challengeId");
            Map<String, Object> challenge = challengeId == null ? null : proofs.challenge(challengeId);
            assessment.complete(reader.read(ProofText.of(proof, challenge)), reader.model());
        } catch (AnthropicServiceException e) {
            log.warn("First read failed for proof {}: {}", proofId, e.getMessage());
            assessment.fail("The AI service returned an error (" + e.statusCode() + ").");
        } catch (RuntimeException e) {
            log.warn("First read failed for proof {}", proofId, e);
            assessment.fail(e.getMessage());
        }
        assessments.save(assessment);
    }
}

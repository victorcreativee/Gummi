package com.gummi.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.dto.MySkillEvaluation;
import com.gummi.ai.dto.SkillReading;
import com.gummi.ai.dto.SkillReport;
import com.gummi.ai.model.AssessmentStatus;
import com.gummi.ai.model.SkillEvaluation;
import com.gummi.ai.repository.SkillEvaluationRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class SkillEvaluationService {

    /** How long a running evaluation may take before a new request starts it again. */
    private static final Duration PATIENCE = Duration.ofMinutes(5);
    /** The newest proofs are enough to judge from, and keep each evaluation's cost predictable. */
    private static final int MAX_PROOFS = 10;

    private final EvidenceClient evidence;
    private final SkillEvaluationRepository evaluations;
    private final ProofReader reader;
    private final SkillEvaluationRunner runner;
    private final ObjectMapper json;

    public SkillEvaluationService(
            EvidenceClient evidence,
            SkillEvaluationRepository evaluations,
            ProofReader reader,
            SkillEvaluationRunner runner,
            ObjectMapper json
    ) {
        this.evidence = evidence;
        this.evaluations = evaluations;
        this.reader = reader;
        this.runner = runner;
        this.json = json;
    }

    public SkillReport report(UUID userId) {
        return new SkillReport(SkillChecker.check(evidence.skills(userId), evidence.proofs(userId)));
    }

    public MySkillEvaluation mine(UUID userId) {
        if (!reader.isConfigured()) {
            return new MySkillEvaluation(false, AssessmentStatus.UNAVAILABLE, null, false, null);
        }
        Optional<SkillEvaluation> found = evaluations.findByUserId(userId);
        if (found.isEmpty()) {
            return new MySkillEvaluation(true, null, null, false, null);
        }
        SkillEvaluation evaluation = found.get();
        return new MySkillEvaluation(true, evaluation.getStatus(), parse(evaluation.getReading()),
                evaluation.isCurrentFor(EvidenceText.fingerprint(evidenceText(userId))), evaluation.getCompletedAt());
    }

    /** Sends the work to the model, unless nothing has changed since the last evaluation. */
    public MySkillEvaluation request(UUID userId) {
        if (!reader.isConfigured()) {
            return mine(userId);
        }
        List<String> skills = evidence.skills(userId);
        if (skills.isEmpty() || evidence.proofs(userId).isEmpty()) {
            throw new IllegalArgumentException("Add a skill and share a proof first, so there's work to evaluate.");
        }

        String text = evidenceText(userId);
        String fingerprint = EvidenceText.fingerprint(text);
        SkillEvaluation evaluation = evaluations.findByUserId(userId).orElseGet(() -> new SkillEvaluation(userId));
        if (!evaluation.isCurrentFor(fingerprint) && !evaluation.isRunning(PATIENCE)) {
            evaluation.start(fingerprint);
            evaluations.save(evaluation);
            runner.run(userId, text);
        }
        return mine(userId);
    }

    private String evidenceText(UUID userId) {
        List<Map<String, Object>> proofs = evidence.proofs(userId).stream().limit(MAX_PROOFS).toList();
        Map<Object, List<Map<String, Object>>> reviews = new LinkedHashMap<>();
        proofs.forEach(proof -> reviews.put(proof.get("id"), evidence.reviews(proof.get("id"))));
        return EvidenceText.of(evidence.skills(userId), proofs, reviews);
    }

    private SkillReading parse(String reading) {
        if (reading == null) return null;
        try {
            return json.readValue(reading, SkillReading.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}

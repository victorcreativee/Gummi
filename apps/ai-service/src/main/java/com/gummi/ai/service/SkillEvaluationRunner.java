package com.gummi.ai.service;

import com.anthropic.errors.AnthropicServiceException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.model.SkillEvaluation;
import com.gummi.ai.repository.SkillEvaluationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Runs AI skill evaluations off the request thread. */
@Component
public class SkillEvaluationRunner {

    private static final Logger log = LoggerFactory.getLogger(SkillEvaluationRunner.class);

    private final SkillEvaluationRepository evaluations;
    private final ProofReader reader;
    private final ObjectMapper json;

    public SkillEvaluationRunner(SkillEvaluationRepository evaluations, ProofReader reader, ObjectMapper json) {
        this.evaluations = evaluations;
        this.reader = reader;
        this.json = json;
    }

    @Async
    public void run(UUID userId, String evidence) {
        SkillEvaluation evaluation = evaluations.findByUserId(userId).orElseThrow();
        try {
            evaluation.complete(json.writeValueAsString(reader.readSkills(evidence)), reader.model());
        } catch (AnthropicServiceException e) {
            log.warn("Skill evaluation failed for {}: {}", userId, e.getMessage());
            evaluation.fail("The AI service returned an error (" + e.statusCode() + ").");
        } catch (JsonProcessingException | RuntimeException e) {
            log.warn("Skill evaluation failed for {}", userId, e);
            evaluation.fail(e.getMessage());
        }
        evaluations.save(evaluation);
    }
}

package com.gummi.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.CareerModel;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.repository.CareerModelRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Runs Gummi's evaluator off the request thread. Anything that goes wrong is never a pass. */
@Component
public class ProfessionalEvaluationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProfessionalEvaluationRunner.class);

    private final ProfessionalEvaluationRepository evaluations;
    private final CareerModelRepository models;
    private final ObjectMapper json;

    public ProfessionalEvaluationRunner(
            ProfessionalEvaluationRepository evaluations,
            CareerModelRepository models,
            ObjectMapper json
    ) {
        this.evaluations = evaluations;
        this.models = models;
        this.json = json;
    }

    @Async
    public void run(UUID userId, CareerCategory career, List<Map<String, Object>> work, Map<Object, List<Map<String, Object>>> reviews) {
        ProfessionalEvaluation evaluation = evaluations.findByUserIdAndCareer(userId, career).orElseThrow();
        try {
            Optional<CareerModel> trained = models.findById(career);
            GummiEvaluator.Result result = GummiEvaluator.evaluate(career, work, reviews, trained
                    .map(m -> new CareerTrainer.Model(m.weightValues(), m.getBias())).orElse(null));
            evaluation.complete(result.reading().decision(), json.writeValueAsString(result.reading()),
                    trained.map(CareerModel::name).orElse(GummiEvaluator.VERSION), result.score(),
                    json.writeValueAsString(result.signals()));
        } catch (JsonProcessingException | RuntimeException e) {
            log.warn("Professional evaluation failed for {}", userId, e);
            evaluation.fail(e.getMessage());
        }
        evaluations.save(evaluation);
    }
}

package com.gummi.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.dto.ProfessionalReading;
import com.gummi.ai.dto.ProfessionalStanding;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.CareerModel;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.repository.CareerModelRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Decides who is a Professional in a career: the step from free membership to real access. */
@Service
public class ProfessionalEvaluationService {

    /** One piece of work could be a lucky write-up; the evaluator needs to see a pattern. */
    static final int PROOFS_NEEDED = 2;
    /** Each attempt costs money and a "not yet" needs real work to change, so attempts are spaced out. */
    static final Duration WAIT_AFTER_NOT_YET = Duration.ofDays(7);
    private static final Duration PATIENCE = Duration.ofMinutes(5);
    private static final int MAX_PROOFS = 10;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    private final EvidenceClient evidence;
    private final ProfessionalEvaluationRepository evaluations;
    private final ProfessionalEvaluationRunner runner;
    private final CareerModelRepository models;
    private final ObjectMapper json;

    public ProfessionalEvaluationService(
            EvidenceClient evidence,
            ProfessionalEvaluationRepository evaluations,
            ProfessionalEvaluationRunner runner,
            CareerModelRepository models,
            ObjectMapper json
    ) {
        this.evidence = evidence;
        this.evaluations = evaluations;
        this.runner = runner;
        this.models = models;
        this.json = json;
    }

    /** Public: being a Professional is what the badge says, so anyone may read it. */
    public List<CareerCategory> careersOf(UUID userId) {
        return evaluations.findByUserId(userId).stream()
                .filter(ProfessionalEvaluation::isProfessional)
                .map(ProfessionalEvaluation::getCareer)
                .toList();
    }

    public ProfessionalStanding standing(UUID userId, BiFunction<UUID, CareerCategory, Instant> testWaits) {
        List<Map<String, Object>> proofs = evidence.proofs(userId);
        Map<CareerCategory, ProfessionalEvaluation> found = evaluations.findByUserId(userId).stream()
                .collect(Collectors.toMap(ProfessionalEvaluation::getCareer, Function.identity()));

        List<ProfessionalStanding.Career> careers = Arrays.stream(CareerCategory.values()).map(career -> {
            List<Map<String, Object>> work = workIn(career, proofs);
            List<ProfessionalStanding.Work> listed = work.stream()
                    .map(p -> new ProfessionalStanding.Work(String.valueOf(p.get("id")), String.valueOf(p.get("title")), String.valueOf(p.get("proofLink"))))
                    .toList();
            ProfessionalEvaluation e = found.get(career);
            if (e == null) {
                return new ProfessionalStanding.Career(career, work.size(), false, null, null, null, false, listed, null, null, false, false, null);
            }
            return new ProfessionalStanding.Career(career, work.size(), e.isProfessional(), e.getStatus(), parse(e.getReading()),
                    e.tryAgainFrom(WAIT_AFTER_NOT_YET), e.isWriteUpPassed(), listed, e.getOwnershipCode(), e.getOwnershipLink(),
                    e.isOwnershipVerified(), e.isTestPassed(), testWaits.apply(userId, career));
        }).toList();
        return new ProfessionalStanding(PROOFS_NEEDED, careers);
    }

    public void request(UUID userId, CareerCategory career) {
        ProfessionalEvaluation evaluation = evaluations.findByUserIdAndCareer(userId, career)
                .orElseGet(() -> new ProfessionalEvaluation(userId, career));
        if (evaluation.isRevoked()) {
            throw new IllegalArgumentException("Your status in " + career.label() + " was removed after a review. Contact Gummi.");
        }
        if (evaluation.isWriteUpPassed() || evaluation.isRunning(PATIENCE)) {
            return;
        }

        List<Map<String, Object>> work = workIn(career, evidence.proofs(userId));
        if (work.size() < PROOFS_NEEDED) {
            throw new IllegalArgumentException(
                    "Share at least " + PROOFS_NEEDED + " pieces of work in " + career.label() + " first.");
        }
        Instant opens = evaluation.tryAgainFrom(WAIT_AFTER_NOT_YET);
        if (opens != null && opens.isAfter(Instant.now())) {
            throw new IllegalArgumentException("You can ask again from " + DAY.format(opens) + ".");
        }

        Map<Object, List<Map<String, Object>>> reviews = reviewsOf(work);
        String fingerprint = EvidenceText.fingerprint(
                standardFor(career) + EvidenceText.of(evidence.skills(userId), work, reviews));
        if (evaluation.hasRead(fingerprint)) {
            throw new IllegalArgumentException("Your work hasn't changed since the last evaluation. Add to it first.");
        }
        evaluation.start(fingerprint);
        evaluations.save(evaluation);
        runner.run(userId, career, work, reviews);
    }

    /** Part of the fingerprint: when Experts retrain a career, the same work may be read afresh. */
    private String standardFor(CareerCategory career) {
        return models.findById(career).map(CareerModel::name).orElse(GummiEvaluator.VERSION);
    }

    /** What an Expert judges: the work behind an evaluation. */
    public List<Map<String, Object>> workOf(ProfessionalEvaluation evaluation) {
        return workIn(evaluation.getCareer(), evidence.proofs(evaluation.getUserId()));
    }

    /** Someone's own work in this career. Suspected copies are never evidence. */
    private List<Map<String, Object>> workIn(CareerCategory career, List<Map<String, Object>> proofs) {
        return proofs.stream()
                .filter(proof -> career.name().equals(proof.get("careerCategory")))
                .filter(proof -> proof.get("duplicateOfProofId") == null)
                .limit(MAX_PROOFS)
                .toList();
    }

    private Map<Object, List<Map<String, Object>>> reviewsOf(List<Map<String, Object>> work) {
        Map<Object, List<Map<String, Object>>> reviews = new LinkedHashMap<>();
        work.forEach(proof -> reviews.put(proof.get("id"), evidence.reviews(proof.get("id"))));
        return reviews;
    }

    private ProfessionalReading parse(String reading) {
        if (reading == null) return null;
        try {
            return json.readValue(reading, ProfessionalReading.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}

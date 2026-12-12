package com.gummi.ai.dto;

import com.gummi.ai.model.CareerCategory;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** How the evaluator is deciding, career by career, and its latest decisions. */
public record EvaluatorOverview(List<CareerStats> careers, List<Decision> recent) {

    public record CareerStats(CareerCategory career, int evaluated, int writeUpsPassed, int professionals, int experts,
                              int questions, String standard) {
    }

    public record Decision(UUID evaluationId, UUID userId, CareerCategory career, Integer score, boolean writeUpPassed,
                           boolean ownershipVerified, boolean testPassed, boolean professional, boolean revoked,
                           String model, Instant at) {
    }
}

package com.gummi.ai.dto;

import com.gummi.ai.model.ProfessionalDecision;

import java.util.List;

/** What the evaluator tells someone: its decision, why, and what to do next. */
public record ProfessionalReading(
        ProfessionalDecision decision,
        String summary,
        List<String> strengths,
        List<String> gaps,
        String nextStep
) {
}

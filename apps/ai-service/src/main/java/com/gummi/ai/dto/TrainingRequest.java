package com.gummi.ai.dto;

import com.gummi.ai.model.ProfessionalDecision;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** The gateway fills userId and role from the login token; the rest comes from the Expert. */
public record TrainingRequest(
        @NotNull UUID userId,
        @NotBlank String role,
        UUID evaluationId,
        ProfessionalDecision decision,
        @Size(max = 500, message = "Keep the note under 500 characters") String note,
        UUID questionId,
        @Size(max = 500, message = "Keep the question under 500 characters") String prompt,
        List<@Size(max = 300, message = "Keep each answer under 300 characters") String> answers
) {
}

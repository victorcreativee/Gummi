package com.gummi.ai.dto;

import com.gummi.ai.model.CareerCategory;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** The gateway fills userId from the login token; the career comes from the person. */
public record ProfessionalRequest(@NotNull UUID userId, @NotNull CareerCategory career) {
}

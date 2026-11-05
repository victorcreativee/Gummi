package com.gummi.ai.dto;

import com.gummi.ai.model.CareerCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** The gateway fills userId and role from the login token. */
public record ExpertRequest(@NotNull UUID userId, @NotBlank String role, CareerCategory career) {
}

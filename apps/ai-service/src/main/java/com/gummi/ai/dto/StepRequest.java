package com.gummi.ai.dto;

import com.gummi.ai.model.CareerCategory;
import jakarta.validation.constraints.NotNull;

import java.util.Map;
import java.util.UUID;

/** A step towards Professional. The gateway fills userId from the login token. */
public record StepRequest(@NotNull UUID userId, @NotNull CareerCategory career, String proofId, Map<UUID, Integer> answers) {
}

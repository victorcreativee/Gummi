package com.gummi.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RatingRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @NotNull(message = "Choose who you're rating") UUID rateeId,
        @NotNull(message = "Rate reliability") @Min(value = 1, message = "Ratings go from 1 to 5") @Max(value = 5, message = "Ratings go from 1 to 5") Integer reliability,
        @NotNull(message = "Rate contribution") @Min(value = 1, message = "Ratings go from 1 to 5") @Max(value = 5, message = "Ratings go from 1 to 5") Integer contribution,
        @NotNull(message = "Rate communication") @Min(value = 1, message = "Ratings go from 1 to 5") @Max(value = 5, message = "Ratings go from 1 to 5") Integer communication,
        @NotNull(message = "Rate delivery") @Min(value = 1, message = "Ratings go from 1 to 5") @Max(value = 5, message = "Ratings go from 1 to 5") Integer delivery
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

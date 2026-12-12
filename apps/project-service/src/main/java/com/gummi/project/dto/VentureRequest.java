package com.gummi.project.dto;

import com.gummi.project.model.VentureStage;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.UUID;

public record VentureRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,

        /** Only when launching: the completed project it grows from. */
        UUID projectId,

        @NotBlank(message = "Give the venture a name") @Size(max = 80, message = "The name is too long") String name,
        @NotBlank(message = "Say in one line what it does") @Size(max = 140, message = "Keep the one-liner under 140 characters") String tagline,
        @NotBlank(message = "Tell its story") @Size(min = 50, max = 2000, message = "The story should be 50 to 2000 characters") String story,
        @Size(max = 4, message = "Choose up to four fields") List<String> careers,
        @NotNull(message = "Choose a stage") VentureStage stage,
        @Size(max = 300, message = "The website address is too long") String website,
        @Size(max = 255, message = "Keep the roles list under 255 characters") String lookingFor,
        boolean seekingFunding,
        @Min(value = 1, message = "The amount must be positive") @Max(value = 1_000_000_000, message = "That amount is too large") Integer fundingAmount,
        String fundingCurrency,
        @Size(max = 500, message = "Keep what the money is for under 500 characters") String fundingUse
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

package com.gummi.opportunity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ApplyRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,

        @NotBlank(message = "Say why you're a fit")
        @Size(min = 30, max = 1500, message = "Your note should be 30 to 1500 characters")
        String note,

        @Size(max = 3, message = "Pick up to three proofs") List<UUID> proofIds
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

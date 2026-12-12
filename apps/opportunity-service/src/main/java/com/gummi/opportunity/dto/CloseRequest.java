package com.gummi.opportunity.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Closing an opportunity, with an optional note to everyone still waiting for an answer. */
public record CloseRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @Size(max = 600, message = "Keep the note under 600 characters") String message
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

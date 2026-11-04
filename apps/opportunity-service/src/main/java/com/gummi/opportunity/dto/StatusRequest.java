package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record StatusRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @NotNull(message = "Choose a status") ApplicationStatus status,

        /** With an offer: how to reach the poster and what happens next. */
        @Size(max = 1000, message = "Keep the message under 1000 characters") String message
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StatusRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @NotNull(message = "Choose a status") ApplicationStatus status
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

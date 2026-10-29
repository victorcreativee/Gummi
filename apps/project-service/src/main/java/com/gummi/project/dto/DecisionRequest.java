package com.gummi.project.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DecisionRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @NotNull(message = "Accept or decline") Boolean accept
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

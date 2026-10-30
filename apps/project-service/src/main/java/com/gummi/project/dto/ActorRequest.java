package com.gummi.project.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** For actions that need nothing but who is acting. */
public record ActorRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

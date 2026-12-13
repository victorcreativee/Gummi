package com.gummi.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Venture updates and watching. The gateway fills the actor from the login token. */
public final class ScoutRequests {

    private ScoutRequests() {
    }

    public record Update(@NotNull UUID actorId, String actorName, String actorRole,
                         @NotBlank(message = "Give the update a headline") @Size(max = 120, message = "Keep the headline under 120 characters") String headline,
                         @NotBlank(message = "Say what happened") @Size(max = 2000, message = "Keep it under 2000 characters") String body) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }

    public record Watch(@NotNull UUID actorId, String actorName, String actorRole, boolean watching) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }
}

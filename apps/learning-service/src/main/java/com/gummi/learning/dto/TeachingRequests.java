package com.gummi.learning.dto;

import jakarta.validation.constraints.*;

import java.util.UUID;

/** Bodies for after a session. The gateway fills the actor from the login token. */
public final class TeachingRequests {

    private TeachingRequests() {
    }

    public record Feedback(@NotNull UUID actorId, String actorName, String actorRole,
                           @NotNull @Min(value = 1, message = "Rate it from 1 to 5") @Max(value = 5, message = "Rate it from 1 to 5") Integer rating,
                           @Size(max = 600, message = "Keep it under 600 characters") String comment,
                           boolean shared) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }

    public record FollowUp(@NotNull UUID actorId, String actorName, String actorRole,
                           @NotBlank(message = "Write the follow-up first") @Size(max = 1500, message = "Keep it under 1500 characters") String body) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }
}

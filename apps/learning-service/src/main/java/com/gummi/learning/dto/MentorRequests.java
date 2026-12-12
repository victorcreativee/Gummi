package com.gummi.learning.dto;

import com.gummi.learning.model.CareerCategory;
import jakarta.validation.constraints.*;

import java.util.UUID;

/** Bodies for mentoring. The actor fields are filled by the gateway from the login token. */
public final class MentorRequests {

    private MentorRequests() {
    }

    public record Offer(
            @NotNull UUID actorId, String actorName, String actorRole,
            @NotNull(message = "Choose the field you'll mentor in") CareerCategory career,
            @NotBlank(message = "Say what you can help with")
            @Size(min = 30, max = 600, message = "Say what you can help with in 30 to 600 characters")
            String about,
            @Min(value = 1, message = "Take at least one person") @Max(value = 5, message = "Five people at a time is the most")
            int spots,
            boolean open) {

        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }

    public record Ask(
            @NotNull UUID actorId, String actorName, String actorRole,
            @NotBlank(message = "Say what you're working towards")
            @Size(min = 30, max = 600, message = "Say what you're working towards in 30 to 600 characters")
            String goal,
            UUID proofId) {

        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }

    public record Note(
            @NotNull UUID actorId, String actorName, String actorRole,
            @NotBlank(message = "Write the note first")
            @Size(min = 10, max = 1000, message = "A check-in is 10 to 1000 characters")
            String note) {

        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }

    public record End(
            @NotNull UUID actorId, String actorName, String actorRole,
            Boolean helpful,
            @Size(max = 400, message = "Keep the thank-you under 400 characters")
            String thanks,
            boolean thanksPublic) {

        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }
}

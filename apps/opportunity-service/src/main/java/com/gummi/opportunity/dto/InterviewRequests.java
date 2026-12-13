package com.gummi.opportunity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class InterviewRequests {

    private InterviewRequests() {
    }

    /** The poster offers one to three times, and where. */
    public record Propose(
            @NotNull UUID actorId,
            String actorName,
            String actorRole,
            @NotNull(message = "Offer at least one time") @Size(min = 1, max = 3, message = "Offer one to three times") List<Instant> times,
            @NotBlank(message = "Say where: a place or a call link") @Size(max = 200, message = "Keep where under 200 characters") String where
    ) {
        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }

    /** The applicant picks one of the times, or (with no time) asks for others. */
    public record Reply(
            @NotNull UUID actorId,
            String actorName,
            String actorRole,
            Instant time,
            @Size(max = 300, message = "Keep the note under 300 characters") String note
    ) {
        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }
}

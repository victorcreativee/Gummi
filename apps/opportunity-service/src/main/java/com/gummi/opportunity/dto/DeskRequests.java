package com.gummi.opportunity.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Hiring desk requests. The gateway fills the actor from the login token. */
public final class DeskRequests {

    private DeskRequests() {
    }

    /** rating null and note empty clears the note. */
    public record Note(@NotNull UUID actorId, String actorName, String actorRole,
                       @Min(value = 1, message = "Rate from 1 to 5") @Max(value = 5, message = "Rate from 1 to 5") Integer rating,
                       @Size(max = 1000, message = "Keep the note under 1000 characters") String note) {
        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }
}

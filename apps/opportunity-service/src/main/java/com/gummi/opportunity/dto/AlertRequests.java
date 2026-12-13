package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.CareerCategory;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** Opportunity alert requests. The gateway fills the actor from the login token. */
public final class AlertRequests {

    private AlertRequests() {
    }

    /** An empty list turns alerts off. */
    public record Update(@NotNull UUID actorId, String actorName, String actorRole,
                         @NotNull(message = "Say which fields to follow") List<CareerCategory> careers) {
        public Actor actor() {
            return new Actor(actorId, actorName, actorRole);
        }
    }

    /** What someone follows, and whether their role can follow at all. */
    public record View(boolean canFollow, List<CareerCategory> careers, int maxCareers) {
    }
}

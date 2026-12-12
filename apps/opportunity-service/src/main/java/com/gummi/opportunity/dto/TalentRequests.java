package com.gummi.opportunity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Bodies for shortlists and invitations. The gateway fills the actor from the login token. */
public final class TalentRequests {

    private TalentRequests() {
    }

    public record NewList(@NotNull UUID actorId, String actorName, String actorRole,
                          @NotBlank(message = "Name the list") @Size(max = 80, message = "Keep the name under 80 characters") String name) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }

    public record Pick(@NotNull UUID actorId, String actorName, String actorRole,
                       @NotNull UUID userId,
                       @Size(max = 120) String name,
                       @Size(max = 500, message = "Keep the note under 500 characters") String note) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }

    public record Unpick(@NotNull UUID actorId, String actorName, String actorRole, @NotNull UUID userId) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }

    public record Invite(@NotNull UUID actorId, String actorName, String actorRole,
                         @NotNull UUID opportunityId, @NotNull UUID userId) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }
}

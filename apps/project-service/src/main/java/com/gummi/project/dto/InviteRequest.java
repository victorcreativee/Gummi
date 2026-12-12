package com.gummi.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record InviteRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,

        @NotNull(message = "Choose who to invite")
        UUID userId,

        @NotBlank(message = "Say what they'd do on the team")
        @Size(max = 80, message = "The role is too long")
        String teamRole,

        @Size(max = 500, message = "Keep the note under 500 characters")
        String note
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

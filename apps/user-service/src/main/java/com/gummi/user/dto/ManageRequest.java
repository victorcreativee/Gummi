package com.gummi.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Running a community: rules, moderators, removing people. The gateway fills the actor. */
public record ManageRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        UUID userId,
        @Size(max = 1000, message = "Keep the rules under 1000 characters") String rules,
        Boolean ban
) {
}

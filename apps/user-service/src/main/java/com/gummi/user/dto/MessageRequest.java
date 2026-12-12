package com.gummi.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** The gateway fills the actor from the login token; the rest comes from the person. */
public record MessageRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        UUID toUserId,
        @Size(max = 2000, message = "Keep a message under 2000 characters") String body,
        Boolean blocked
) {
}

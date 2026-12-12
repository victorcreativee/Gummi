package com.gummi.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Any community action. The gateway fills the actor from the login token. */
public record CommunityRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @Size(max = 80, message = "Keep the name under 80 characters") String name,
        @Size(max = 1000, message = "Keep the description under 1000 characters") String description,
        String career,
        @Size(max = 80, message = "Keep the city under 80 characters") String city,
        Boolean open,
        @Size(max = 2000, message = "Keep a post under 2000 characters") String body,
        @Size(max = 500, message = "The link is too long") String link,
        UUID parentId,
        UUID userId
) {
}

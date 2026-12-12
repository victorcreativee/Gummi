package com.gummi.project.dto;

import jakarta.validation.constraints.*;

import java.util.UUID;

public record CreateProjectRequest(
        @NotNull UUID actorId,
        String actorName,
        @NotBlank String actorRole,

        @NotBlank(message = "Give the project a name")
        @Size(max = 160, message = "The name is too long")
        String title,

        @NotBlank(message = "Describe what the team will build")
        @Size(min = 30, max = 2000, message = "The description should be 30 to 2000 characters")
        String description,

        @Size(max = 255, message = "Keep the roles list under 255 characters")
        String neededRoles,

        /** The careers the team needs; at most four. Empty means the lead's own careers. */
        @Size(max = 4, message = "Choose up to four fields")
        java.util.List<String> careers,

        @NotNull(message = "Choose a team size")
        @Min(value = 2, message = "A team has at least 2 people")
        @Max(value = 12, message = "Teams are capped at 12 people")
        Integer teamSize,

        @Size(max = 80, message = "Your role is too long")
        String leadRole
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

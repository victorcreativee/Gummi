package com.gummi.project.dto;

import com.gummi.project.model.ProjectStatus;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StatusRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @NotNull(message = "Choose a status") ProjectStatus status
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

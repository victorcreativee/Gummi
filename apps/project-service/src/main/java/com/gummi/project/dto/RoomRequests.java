package com.gummi.project.dto;

import com.gummi.project.model.ProjectTask;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/** Bodies for a project's team room. The gateway fills the actor from the login token. */
public final class RoomRequests {

    private RoomRequests() {
    }

    /** Creating or editing a task. assigneeId null means nobody yet. */
    public record Task(@NotNull UUID actorId, String actorName, String actorRole,
                       @NotBlank(message = "Say what needs doing") @Size(max = 160, message = "Keep the title under 160 characters") String title,
                       @Size(max = 1000, message = "Keep the detail under 1000 characters") String detail,
                       UUID assigneeId,
                       LocalDate dueOn) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }

    public record Move(@NotNull UUID actorId, String actorName, String actorRole, @NotNull ProjectTask.Status status) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }

    public record Post(@NotNull UUID actorId, String actorName, String actorRole,
                       @NotBlank(message = "Write something first") @Size(max = 2000, message = "Keep it under 2000 characters") String body) {
        public Actor actor() { return new Actor(actorId, actorName, actorRole); }
    }
}

package com.gummi.user.dto;

import com.gummi.user.model.Report;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** The gateway fills the actor from the login token. */
public record ReportRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @NotNull(message = "Say what you're reporting") Report.Target targetType,
        @NotNull UUID targetId,
        UUID targetOwnerId,
        @NotBlank @Size(max = 200) String targetTitle,
        @NotNull(message = "Choose a reason") Report.Reason reason,
        @Size(max = 1000, message = "Keep the note under 1000 characters") String note,
        @Size(max = 300) String targetLink
) {
}

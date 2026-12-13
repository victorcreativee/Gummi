package com.gummi.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Sent by other services, never by browsers. important: safety notices (like content removed after a
 * review) that always arrive, whatever the person's notification settings say.
 */
public record SendNotificationRequest(
        @NotNull UUID userId,
        @NotBlank @Size(max = 300) String message,
        @NotBlank @Size(max = 300) String link,
        Boolean important
) {
    public SendNotificationRequest(UUID userId, String message, String link) {
        this(userId, message, link, null);
    }
}

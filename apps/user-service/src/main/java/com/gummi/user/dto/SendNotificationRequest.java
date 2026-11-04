package com.gummi.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Sent by other services, never by browsers. */
public record SendNotificationRequest(
        @NotNull UUID userId,
        @NotBlank @Size(max = 300) String message,
        @NotBlank @Size(max = 300) String link
) {
}

package com.gummi.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/** Someone's own account. The gateway fills userId from the login token. */
public final class AccountRequests {

    private AccountRequests() {
    }

    public record Me(@NotNull UUID userId) {
    }

    public record ChangePassword(
            @NotNull UUID userId,
            @NotBlank(message = "Enter your current password") String currentPassword,
            @NotBlank(message = "Enter a new password")
            @Size(min = 8, max = 72, message = "Password must be 8 to 72 characters") String newPassword) {
    }

    public record View(String fullName, String email, String role, Instant joinedAt,
                       Instant passwordChangedAt, Instant signedOutEverywhereAt) {
    }
}

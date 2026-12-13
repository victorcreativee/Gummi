package com.gummi.user.dto;

import com.gummi.user.model.SavedKind;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Saved items. The gateway fills userId from the login token. */
public final class SavedRequests {

    private SavedRequests() {
    }

    public record Mine(@NotNull UUID userId) {
    }

    /** title only matters when saving; it's cut to fit. */
    public record Item(@NotNull UUID userId,
                       @NotNull(message = "Say what kind of thing this is") SavedKind kind,
                       @NotNull(message = "Say what to save") UUID targetId,
                       String title) {
    }

    public record Status(boolean saved) {
    }
}

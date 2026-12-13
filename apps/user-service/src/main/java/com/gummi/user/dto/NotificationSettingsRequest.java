package com.gummi.user.dto;

import com.gummi.user.model.NotificationKind;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** The gateway fills userId from the login token. Set kind and on, or communityId and muted. */
public record NotificationSettingsRequest(@NotNull UUID userId, NotificationKind kind, Boolean on, UUID communityId, Boolean muted) {
}

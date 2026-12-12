package com.gummi.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/** Someone opened a profile or proof. The gateway fills the actor from the login token. */
public record ViewRequest(@NotNull UUID actorId, String actorName, String actorRole,
                          @NotNull @Pattern(regexp = "PROFILE|PROOF") String kind,
                          @NotNull UUID objectId) {
}

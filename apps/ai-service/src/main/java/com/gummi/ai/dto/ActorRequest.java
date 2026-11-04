package com.gummi.ai.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** Who is asking. The gateway fills this from the login token, never from the client. */
public record ActorRequest(@NotNull UUID userId) {
}

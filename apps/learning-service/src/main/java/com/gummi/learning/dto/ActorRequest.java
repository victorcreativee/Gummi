package com.gummi.learning.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** A body with nothing but who's acting, for actions like reserving a seat. */
public record ActorRequest(@NotNull UUID actorId, String actorName, String actorRole) {

    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

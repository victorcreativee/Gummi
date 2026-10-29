package com.gummi.opportunity.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** A body with nothing but who's acting, for actions like withdrawing an application. */
public record ActorRequest(@NotNull UUID actorId, String actorName, String actorRole) {

    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

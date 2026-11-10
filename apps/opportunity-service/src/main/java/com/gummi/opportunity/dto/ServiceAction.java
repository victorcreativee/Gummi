package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.ServiceRequestStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Any step on a service or a request: what's set depends on the step. */
public record ServiceAction(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,
        @Size(max = 1500, message = "Keep it under 1500 characters") String text,
        ServiceRequestStatus status,
        @Size(max = 500, message = "The link is too long") String link,
        @Min(value = 1, message = "Rate from 1 to 5") @Max(value = 5, message = "Rate from 1 to 5") Integer rating,
        Boolean active
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

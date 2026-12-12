package com.gummi.learning.dto;

import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.SessionFormat;
import com.gummi.learning.model.StepKind;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.UUID;

public record PathRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,

        @NotBlank(message = "Give the path a name")
        @Size(max = 120, message = "The name is too long")
        String title,

        @NotBlank(message = "Say who the path is for and where it leads")
        @Size(min = 30, max = 600, message = "The summary should be 30 to 600 characters")
        String summary,

        @NotNull(message = "Choose the career this path is for")
        CareerCategory career,

        @NotNull(message = "Add at least one step")
        @Size(min = 1, max = 12, message = "A path has 1 to 12 steps")
        List<@Valid Step> steps
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }

    /** A step as sent by the builder. An id keeps an existing step (and anything linked to it). */
    public record Step(
            UUID id,
            @NotNull(message = "Choose what each step asks for") StepKind kind,
            @NotBlank(message = "Give each step a title") @Size(max = 120, message = "A step title is too long") String title,
            @Size(max = 600, message = "Keep each step's detail under 600 characters") String detail,
            UUID challengeId,
            SessionFormat format
    ) {
    }
}

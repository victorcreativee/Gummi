package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.CareerCategory;
import com.gummi.opportunity.model.OpportunityType;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.UUID;

/** Same rules as posting; requirements are fixed once someone has applied. */
public record UpdateOpportunityRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,

        @NotNull(message = "Choose a type") OpportunityType type,

        @NotBlank(message = "Give it a title")
        @Size(max = 160, message = "The title is too long")
        String title,

        @NotBlank(message = "Describe the opportunity")
        @Size(min = 50, max = 3000, message = "The description should be 50 to 3000 characters")
        String description,

        @NotNull(message = "Choose a field") CareerCategory careerCategory,

        @Size(max = 120, message = "The location is too long") String location,
        @Size(max = 120, message = "The pay or amount is too long") String compensation,

        @Min(value = 0, message = "Verified proofs can't be negative")
        @Max(value = 10, message = "Ask for at most 10 verified proofs")
        Integer minVerifiedProofs,

        @DecimalMin(value = "1.0", message = "The collaboration score goes from 1 to 5")
        @DecimalMax(value = "5.0", message = "The collaboration score goes from 1 to 5")
        Double minCollaborationScore,

        @FutureOrPresent(message = "The closing date can't be in the past") LocalDate closesOn
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

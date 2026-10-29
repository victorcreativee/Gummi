package com.gummi.proof.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Reviewer fields are set by the gateway from the caller's token, never by the browser. */
public class CreateReviewRequest {

    @NotNull(message = "Reviewer is required")
    private UUID reviewerId;

    private String reviewerName;

    @NotBlank(message = "Reviewer role is required")
    private String reviewerRole;

    @NotNull(message = "Rate the quality")
    @Min(value = 1, message = "Ratings go from 1 to 5")
    @Max(value = 5, message = "Ratings go from 1 to 5")
    private Integer quality;

    @NotNull(message = "Rate the execution")
    @Min(value = 1, message = "Ratings go from 1 to 5")
    @Max(value = 5, message = "Ratings go from 1 to 5")
    private Integer execution;

    @NotNull(message = "Rate the originality")
    @Min(value = 1, message = "Ratings go from 1 to 5")
    @Max(value = 5, message = "Ratings go from 1 to 5")
    private Integer originality;

    @NotBlank(message = "Say what works in this piece")
    @Size(min = 20, max = 1500, message = "Write at least a sentence about what works (20+ characters)")
    private String strengths;

    @Size(max = 1500, message = "Suggestions are too long")
    private String suggestions;

    public UUID getReviewerId() {
        return reviewerId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public String getReviewerRole() {
        return reviewerRole;
    }

    public Integer getQuality() {
        return quality;
    }

    public Integer getExecution() {
        return execution;
    }

    public Integer getOriginality() {
        return originality;
    }

    public String getStrengths() {
        return strengths;
    }

    public String getSuggestions() {
        return suggestions;
    }
}

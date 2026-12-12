package com.gummi.learning.dto;

import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.SessionFormat;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.UUID;

/** Same rules as creating a session; the host can change it until it starts. */
public record UpdateSessionRequest(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,

        @NotBlank(message = "Give the session a title")
        @Size(max = 160, message = "The title is too long")
        String title,

        @NotBlank(message = "Say what people will learn")
        @Size(min = 30, max = 2000, message = "The summary should be 30 to 2000 characters")
        String summary,

        @NotNull(message = "Choose a format") SessionFormat format,
        @NotNull(message = "Choose a field") CareerCategory careerCategory,

        @NotNull(message = "Choose when it starts")
        @Future(message = "The start time has to be in the future")
        Instant startsAt,

        @NotNull(message = "Choose how long it runs")
        @Min(value = 30, message = "Sessions run at least 30 minutes")
        @Max(value = 480, message = "Sessions run at most 8 hours")
        Integer durationMinutes,

        @NotNull(message = "Choose how many seats")
        @Min(value = 1, message = "Offer at least one seat")
        @Max(value = 200, message = "Sessions are capped at 200 seats")
        Integer capacity,

        @NotNull(message = "Choose a price")
        @Min(value = 0, message = "The price can't be negative")
        Integer price,

        @Pattern(regexp = "USD|RWF", message = "Choose US dollars or Rwandan francs")
        String currency,

        @NotBlank(message = "Add the meeting link")
        @Size(max = 500, message = "The meeting link is too long")
        @Pattern(regexp = "^https://\\S+$", message = "The meeting link should start with https://")
        String meetingLink,

        UUID challengeId
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

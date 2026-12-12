package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.CareerCategory;
import jakarta.validation.constraints.*;

import java.util.UUID;

public record ServiceInput(
        @NotNull UUID actorId,
        String actorName,
        String actorRole,

        @NotNull(message = "Choose a career") CareerCategory career,

        @NotBlank(message = "Give it a title")
        @Size(max = 120, message = "Keep the title under 120 characters") String title,

        @NotBlank(message = "Describe the service")
        @Size(min = 40, max = 1500, message = "The description should be 40 to 1500 characters") String summary,

        @NotBlank(message = "Say what's included")
        @Size(max = 1500, message = "Keep what's included under 1500 characters") String includes,

        @NotNull(message = "Set a price")
        @Min(value = 1, message = "The price starts at 1")
        @Max(value = 100000000, message = "Keep the price under 100,000,000") Integer price,

        @Pattern(regexp = "USD|RWF", message = "Choose US dollars or Rwandan francs") String currency,

        @NotNull(message = "Set a delivery time")
        @Min(value = 1, message = "Delivery takes at least a day")
        @Max(value = 90, message = "Keep delivery within 90 days") Integer deliveryDays
) {
    public Actor actor() {
        return new Actor(actorId, actorName, actorRole);
    }
}

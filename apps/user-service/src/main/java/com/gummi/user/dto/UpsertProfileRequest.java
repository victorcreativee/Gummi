package com.gummi.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public class UpsertProfileRequest {

    @NotNull(message = "User ID is required")
    private UUID userId;

    @Size(max = 120, message = "The headline can be at most 120 characters")
    private String headline;

    @Size(max = 120, message = "The location can be at most 120 characters")
    private String location;

    @Size(max = 120, message = "Availability can be at most 120 characters")
    private String availability;

    @Size(max = 500, message = "What you're building can be at most 500 characters")
    private String buildingNow;

    @Size(max = 1000, message = "Your story can be at most 1000 characters")
    private String story;

    public UUID getUserId() {
        return userId;
    }

    public String getHeadline() {
        return headline;
    }

    public String getLocation() {
        return location;
    }

    public String getAvailability() {
        return availability;
    }

    public String getBuildingNow() {
        return buildingNow;
    }

    public String getStory() {
        return story;
    }
}
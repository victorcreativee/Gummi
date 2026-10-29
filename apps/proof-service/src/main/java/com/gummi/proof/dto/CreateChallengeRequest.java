package com.gummi.proof.dto;

import com.gummi.proof.model.CareerCategory;
import com.gummi.proof.model.ChallengeLevel;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public class CreateChallengeRequest {

    @NotNull(message = "Creator is required")
    private UUID creatorId;

    @NotBlank(message = "Creator role is required")
    private String creatorRole;

    private String creatorName;

    @NotBlank(message = "Give the challenge a title")
    @Size(max = 160, message = "Title is too long")
    private String title;

    @NotNull(message = "Choose a field")
    private CareerCategory careerCategory;

    @NotNull(message = "Choose a level")
    private ChallengeLevel level;

    @NotBlank(message = "Describe the problem")
    @Size(min = 50, max = 2000, message = "The brief should be 50 to 2000 characters")
    private String brief;

    @NotBlank(message = "Say what people should submit")
    @Size(max = 1200, message = "Deliverables are too long")
    private String deliverables;

    @FutureOrPresent(message = "The deadline can't be in the past")
    private LocalDate deadline;

    public UUID getCreatorId() {
        return creatorId;
    }

    public String getCreatorRole() {
        return creatorRole;
    }

    public String getCreatorName() {
        return creatorName;
    }

    public String getTitle() {
        return title;
    }

    public CareerCategory getCareerCategory() {
        return careerCategory;
    }

    public ChallengeLevel getLevel() {
        return level;
    }

    public String getBrief() {
        return brief;
    }

    public String getDeliverables() {
        return deliverables;
    }

    public LocalDate getDeadline() {
        return deadline;
    }
}

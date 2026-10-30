package com.gummi.talent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public class AddSkillRequest {

    @NotNull(message = "User ID is required")
    private UUID userId;

    @NotBlank(message = "Write a skill first")
    @Size(max = 60, message = "Keep a skill under 60 characters")
    private String skillName;

    public UUID getUserId() {
        return userId;
    }

    public String getSkillName() {
        return skillName;
    }
}
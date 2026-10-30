package com.gummi.proof.dto;

import com.gummi.proof.model.CareerCategory;
import com.gummi.proof.model.ProofType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/** Used both to create a proof and to edit one; limits match the database columns. */
public class CreateProofRequest {

    private static final String WEB_LINK = "^$|^https?://\\S+$";

    @NotNull(message = "User ID is required")
    private UUID userId;

    @NotBlank(message = "Give the proof a title")
    @Size(max = 160, message = "The title can be at most 160 characters")
    private String title;

    @NotNull(message = "Career category is required")
    private CareerCategory careerCategory;

    @NotNull(message = "Proof type is required")
    private ProofType proofType;

    @NotBlank(message = "Add a short summary")
    @Size(max = 1200, message = "The summary can be at most 1200 characters")
    private String description;

    @Size(max = 1200, message = "The problem can be at most 1200 characters")
    private String challenge;

    @Size(max = 1600, message = "The process can be at most 1600 characters")
    private String process;

    @Size(max = 1200, message = "The outcome can be at most 1200 characters")
    private String outcome;

    @Size(max = 500, message = "The link can be at most 500 characters")
    @Pattern(regexp = WEB_LINK, message = "The link should start with http:// or https://")
    private String proofLink;

    @Size(max = 500, message = "The media link can be at most 500 characters")
    @Pattern(regexp = WEB_LINK, message = "The media link should start with http:// or https://")
    private String mediaUrl;

    @Size(max = 500, message = "The tools list can be at most 500 characters")
    private String toolsUsed;

    /** Stamped by the gateway from the login token. */
    private String userRole;
    private String ownerName;

    private UUID challengeId;

    public UUID getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public CareerCategory getCareerCategory() {
        return careerCategory;
    }

    public ProofType getProofType() {
        return proofType;
    }

    public String getDescription() {
        return description;
    }
    public String getChallenge() {
        return challenge;
    }
    
    public String getProcess() {
        return process;
    }
    
    public String getOutcome() {
        return outcome;
    }

    public String getProofLink() {
        return proofLink;
    }

    public String getMediaUrl() {
        return mediaUrl;
    }

    public String getToolsUsed() {
        return toolsUsed;
    }

    public String getUserRole() {
        return userRole;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public UUID getChallengeId() {
        return challengeId;
    }
}

package com.gummi.user.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "builder_profiles")
public class BuilderProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private UUID userId;

    @Column(length = 120)
    private String headline;

    @Column(length = 120)
    private String location;

    @Column(length = 120)
    private String availability;

    @Column(length = 500)
    private String buildingNow;

    @Column(length = 1000)
    private String story;

    /** Their main field, chosen during the welcome. */
    @Column(length = 40)
    private String careerCategory;

    /** What they want from Gummi right now, chosen during the welcome. */
    @Column(length = 30)
    private String goal;

    /** When they finished the welcome; null if they haven't. */
    private Instant onboardedAt;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant updatedAt = Instant.now();

    public String getCareerCategory() {
        return careerCategory;
    }

    public void setCareerCategory(String careerCategory) {
        this.careerCategory = careerCategory;
    }

    /** Private: profiles are public, and this only steers what we suggest to them. */
    @JsonIgnore
    public String getGoal() {
        return goal;
    }

    public void setGoal(String goal) {
        this.goal = goal;
    }

    public Instant getOnboardedAt() {
        return onboardedAt;
    }

    public void markOnboarded() {
        if (onboardedAt == null) {
            onboardedAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getAvailability() {
        return availability;
    }

    public void setAvailability(String availability) {
        this.availability = availability;
    }

    public String getBuildingNow() {
        return buildingNow;
    }

    public void setBuildingNow(String buildingNow) {
        this.buildingNow = buildingNow;
    }

    public String getStory() {
        return story;
    }

    public void setStory(String story) {
        this.story = story;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }
}
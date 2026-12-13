package com.gummi.opportunity.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** The fields someone wants to hear about when a new opportunity is posted. One row per person. */
@Entity
@Table(name = "opportunity_alerts")
public class OpportunityAlert {

    @Id
    private UUID userId;

    /** Career names, comma separated, so a follower lookup is one LIKE query. */
    @Column(nullable = false, length = 400)
    private String careers;

    /** MEMBER or EXPERT when they last saved. Members also need Professional status in the field to apply. */
    @Column(length = 20)
    private String role;

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected OpportunityAlert() {
    }

    public OpportunityAlert(UUID userId) {
        this.userId = userId;
    }

    public UUID getUserId() {
        return userId;
    }

    public List<CareerCategory> getCareers() {
        if (careers == null || careers.isBlank()) return List.of();
        return Arrays.stream(careers.split(",")).map(CareerCategory::valueOf).toList();
    }

    public boolean follows(CareerCategory career) {
        return getCareers().contains(career);
    }

    public void setCareers(List<CareerCategory> chosen) {
        this.careers = String.join(",", chosen.stream().map(Enum::name).toList());
        this.updatedAt = Instant.now();
    }

    public boolean isExpert() {
        return "EXPERT".equals(role);
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

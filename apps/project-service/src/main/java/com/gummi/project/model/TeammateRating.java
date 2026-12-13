package com.gummi.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** One teammate's view of another after a project is completed. Never shown individually. */
@Entity
@Table(
        name = "teammate_ratings",
        uniqueConstraints = @UniqueConstraint(columnNames = {"projectId", "raterId", "rateeId"})
)
public class TeammateRating {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID projectId;

    @Column(nullable = false)
    private UUID raterId;

    @Column(nullable = false)
    private UUID rateeId;

    @Column(nullable = false)
    private Integer reliability;

    @Column(nullable = false)
    private Integer contribution;

    @Column(nullable = false)
    private Integer communication;

    @Column(nullable = false)
    private Integer delivery;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public TeammateRating() {
    }

    public TeammateRating(UUID projectId, UUID raterId, UUID rateeId,
                          int reliability, int contribution, int communication, int delivery) {
        this.projectId = projectId;
        this.raterId = raterId;
        this.rateeId = rateeId;
        this.reliability = reliability;
        this.contribution = contribution;
        this.communication = communication;
        this.delivery = delivery;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public UUID getRaterId() {
        return raterId;
    }

    public UUID getRateeId() {
        return rateeId;
    }

    public Integer getReliability() {
        return reliability;
    }

    public Integer getContribution() {
        return contribution;
    }

    public Integer getCommunication() {
        return communication;
    }

    public Integer getDelivery() {
        return delivery;
    }
}

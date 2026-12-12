package com.gummi.ai.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** The career someone earned Expert status in, which is the one they train and judge. */
@Entity
@Table(name = "expert_careers")
public class ExpertCareer {

    @Id
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Column(nullable = false)
    private Instant earnedAt = Instant.now();

    protected ExpertCareer() {
    }

    public ExpertCareer(UUID userId, CareerCategory career) {
        this.userId = userId;
        this.career = career;
    }

    public UUID getUserId() {
        return userId;
    }

    public CareerCategory getCareer() {
        return career;
    }
}

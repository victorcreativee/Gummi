package com.gummi.learning.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A learner's place in a session, with the price and split as they stood when reserved. */
@Entity
@Table(name = "session_seats", uniqueConstraints = @UniqueConstraint(columnNames = {"sessionId", "userId"}))
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID sessionId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private Integer priceUsd;

    @Column(nullable = false)
    private Integer platformFeeCents;

    @Column(nullable = false)
    private Integer hostEarningsCents;

    /** No payment provider is connected yet, so every seat is unpaid. */
    @Column(nullable = false)
    private boolean paid = false;

    @Column(nullable = false)
    private Instant reservedAt = Instant.now();

    public Seat() {
    }

    public Seat(UUID sessionId, UUID userId, String name, int priceUsd, int platformFeeCents, int hostEarningsCents) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.name = name;
        this.priceUsd = priceUsd;
        this.platformFeeCents = platformFeeCents;
        this.hostEarningsCents = hostEarningsCents;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public Integer getPriceUsd() {
        return priceUsd;
    }

    @JsonIgnore
    public Integer getPlatformFeeCents() {
        return platformFeeCents;
    }

    @JsonIgnore
    public Integer getHostEarningsCents() {
        return hostEarningsCents;
    }

    public boolean isPaid() {
        return paid;
    }

    public Instant getReservedAt() {
        return reservedAt;
    }
}

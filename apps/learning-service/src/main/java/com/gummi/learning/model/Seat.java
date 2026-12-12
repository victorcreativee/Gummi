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

    @Column(name = "price_usd", nullable = false)
    private Integer price;

    /** USD or RWF. Amounts in cents fields are in the currency's smallest unit: cents, or francs. */
    @Column(nullable = false, length = 3, columnDefinition = "varchar(3) default 'USD'")
    private String currency = "USD";

    @Column(nullable = false)
    private Integer platformFeeCents;

    @Column(nullable = false)
    private Integer hostEarningsCents;

    /** True once Gummi has checked the payment with the provider. Free seats are never paid. */
    @Column(nullable = false)
    private boolean paid = false;

    @Column(nullable = false)
    private Instant reservedAt = Instant.now();

    public Seat() {
    }

    public Seat(UUID sessionId, UUID userId, String name, int price, String currency, int platformFeeCents, int hostEarningsCents) {
        this.currency = currency;
        this.sessionId = sessionId;
        this.userId = userId;
        this.name = name;
        this.price = price;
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

    public Integer getPrice() {
        return price;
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

    public void markPaid() {
        this.paid = true;
    }

    public String getCurrency() {
        return currency;
    }
}

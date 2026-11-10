package com.gummi.opportunity.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Something a Professional offers to do, at a set price and time. */
@Entity
@Table(name = "services")
public class ServiceOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 120)
    private String ownerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 1500)
    private String summary;

    /** What the buyer gets: one item per line. */
    @Column(nullable = false, length = 1500)
    private String includes;

    @Column(nullable = false)
    private int priceUsd;

    @Column(nullable = false)
    private int deliveryDays;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Transient
    private int completedCount;

    @Transient
    private Double rating;

    @Transient
    private int ratingCount;

    protected ServiceOffer() {
    }

    public ServiceOffer(UUID ownerId, String ownerName) {
        this.ownerId = ownerId;
        this.ownerName = ownerName;
    }

    public void describe(CareerCategory career, String title, String summary, String includes, int priceUsd, int deliveryDays) {
        this.career = career;
        this.title = title.trim();
        this.summary = summary.trim();
        this.includes = includes.trim();
        this.priceUsd = priceUsd;
        this.deliveryDays = deliveryDays;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public ServiceOffer withStats(int completed, Double rating, int ratingCount) {
        this.completedCount = completed;
        this.rating = rating;
        this.ratingCount = ratingCount;
        return this;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public CareerCategory getCareer() {
        return career;
    }

    public String getTitle() {
        return title;
    }

    public String getSummary() {
        return summary;
    }

    public String getIncludes() {
        return includes;
    }

    public int getPriceUsd() {
        return priceUsd;
    }

    public int getDeliveryDays() {
        return deliveryDays;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public Double getRating() {
        return rating;
    }

    public int getRatingCount() {
        return ratingCount;
    }
}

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

    @Column(name = "price_usd", nullable = false)
    private int price;

    /** USD or RWF, chosen by whoever offers the work. */
    @Column(nullable = false, length = 3, columnDefinition = "varchar(3) default 'USD'")
    private String currency = "USD";

    @Column(nullable = false)
    private int deliveryDays;

    @Column(nullable = false)
    private boolean active = true;

    /** Taken down by Gummi after a report. Its owner can't bring it back. */
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean removed;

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

    public void describe(CareerCategory career, String title, String summary, String includes, int price, String currency, int deliveryDays) {
        this.currency = currency;
        this.career = career;
        this.title = title.trim();
        this.summary = summary.trim();
        this.includes = includes.trim();
        this.price = price;
        this.deliveryDays = deliveryDays;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void remove() {
        this.removed = true;
        this.active = false;
    }

    public boolean isRemoved() {
        return removed;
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

    public int getPrice() {
        return price;
    }

    public String getCurrency() {
        return currency;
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

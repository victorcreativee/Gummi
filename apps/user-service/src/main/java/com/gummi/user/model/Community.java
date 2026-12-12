package com.gummi.user.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A group around a career, a city or a shared goal. */
@Entity
@Table(name = "communities")
public class Community {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 1000)
    private String description;

    /** The career it's about, if it's about one. */
    @Column(length = 40)
    private String career;

    @Column(length = 80)
    private String city;

    /** Open communities let anyone in; the others ask, and the owner decides. */
    @Column(nullable = false)
    private boolean open = true;

    @Column(nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 120)
    private String ownerName;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean removed;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Transient
    private long memberCount;

    @Transient
    private long postCount;

    protected Community() {
    }

    /** What members agree to. Shown before anyone joins. */
    @Column(length = 1000)
    private String rules;

    public String getRules() {
        return rules;
    }

    public void setRules(String rules) {
        this.rules = rules == null || rules.isBlank() ? null : rules.trim();
    }

    public Community(UUID ownerId, String ownerName) {
        this.ownerId = ownerId;
        this.ownerName = ownerName;
    }

    public void describe(String name, String description, String career, String city, boolean open) {
        this.name = name.trim();
        this.description = description.trim();
        this.career = career == null || career.isBlank() ? null : career;
        this.city = city == null || city.isBlank() ? null : city.trim();
        this.open = open;
    }

    public Community withCounts(long members, long posts) {
        this.memberCount = members;
        this.postCount = posts;
        return this;
    }

    public void remove() {
        this.removed = true;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCareer() { return career; }
    public String getCity() { return city; }
    public boolean isOpen() { return open; }
    public UUID getOwnerId() { return ownerId; }
    public String getOwnerName() { return ownerName; }
    public boolean isRemoved() { return removed; }
    public Instant getCreatedAt() { return createdAt; }
    public long getMemberCount() { return memberCount; }
    public long getPostCount() { return postCount; }
}

package com.gummi.learning.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gummi.learning.service.FeePolicy;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A live, practical session taught by an Expert for a small fee. */
@Entity
@Table(name = "learning_sessions")
public class LearningSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 2000)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SessionFormat format;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private CareerCategory careerCategory;

    @Column(nullable = false)
    private Instant startsAt;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false)
    private Integer capacity;

    /** Whole dollars, 0 to 10. Zero is a free session. */
    @Column(name = "price_usd", nullable = false)
    private Integer price;

    /** USD or RWF. Amounts in cents fields are in the currency's smallest unit: cents, or francs. */
    @Column(nullable = false, length = 3, columnDefinition = "varchar(3) default 'USD'")
    private String currency = "USD";

    /** Only shown to the host and people with a seat. */
    @JsonIgnore
    @Column(nullable = false, length = 500)
    private String meetingLink;

    /** A challenge the host set for learners to practise on afterwards. */
    private UUID challengeId;

    @Column(nullable = false)
    private UUID hostId;

    @Column(nullable = false, length = 120)
    private String hostName;

    @Column(nullable = false)
    private boolean cancelled = false;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Transient
    private int seatsTaken;

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title.trim();
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary.trim();
    }

    public SessionFormat getFormat() {
        return format;
    }

    public void setFormat(SessionFormat format) {
        this.format = format;
    }

    public CareerCategory getCareerCategory() {
        return careerCategory;
    }

    public void setCareerCategory(CareerCategory careerCategory) {
        this.careerCategory = careerCategory;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(Instant startsAt) {
        this.startsAt = startsAt;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public Integer getPrice() {
        return price;
    }

    public void setPrice(Integer price) {
        this.price = price;
    }

    public String getMeetingLink() {
        return meetingLink;
    }

    public void setMeetingLink(String meetingLink) {
        this.meetingLink = meetingLink.trim();
    }

    public UUID getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(UUID challengeId) {
        this.challengeId = challengeId;
    }

    public UUID getHostId() {
        return hostId;
    }

    public void setHostId(UUID hostId) {
        this.hostId = hostId;
    }

    public String getHostName() {
        return hostName;
    }

    public void setHostName(String hostName) {
        this.hostName = hostName;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void cancel() {
        this.cancelled = true;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public int getSeatsTaken() {
        return seatsTaken;
    }

    public LearningSession withSeatsTaken(int seatsTaken) {
        this.seatsTaken = seatsTaken;
        return this;
    }

    @JsonProperty("platformFeeCents")
    public int getPlatformFeeCents() {
        return FeePolicy.platformFeeCents(price, currency);
    }

    @JsonProperty("hostEarningsCents")
    public int getHostEarningsCents() {
        return FeePolicy.hostEarningsCents(price, currency);
    }

    @JsonIgnore
    public Instant getEndsAt() {
        return startsAt.plusSeconds(durationMinutes * 60L);
    }

    /** Seats can be taken or given up until the session starts. */
    @JsonProperty("open")
    public boolean isOpen() {
        return !cancelled && Instant.now().isBefore(startsAt);
    }

    @JsonProperty("past")
    public boolean isPast() {
        return Instant.now().isAfter(getEndsAt());
    }
}

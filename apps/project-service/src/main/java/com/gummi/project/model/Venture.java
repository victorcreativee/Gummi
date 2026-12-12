package com.gummi.project.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A startup or organization grown out of a completed Gummi project. Its credibility is the team's
 * record on Gummi: the project it came from and what teammates said about each other.
 */
@Entity
@Table(name = "ventures")
public class Venture {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** The completed project it grew from. One venture per project. */
    @Column(nullable = false, unique = true)
    private UUID projectId;

    @Column(nullable = false)
    private UUID founderId;

    @Column(length = 120)
    private String founderName;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 140)
    private String tagline;

    @Column(nullable = false, length = 2000)
    private String story;

    @Column(length = 400)
    private String careers;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VentureStage stage = VentureStage.PROTOTYPE;

    @Column(length = 300)
    private String website;

    /** Roles they'd like to bring on, comma-separated. */
    @Column(length = 255)
    private String lookingFor;

    @Column(nullable = false)
    private boolean seekingFunding;

    /** In whole units of fundingCurrency. Optional even when seeking funding. */
    private Integer fundingAmount;

    @Column(length = 3)
    private String fundingCurrency;

    @Column(length = 500)
    private String fundingUse;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant updatedAt = Instant.now();

    protected Venture() {
    }

    public Venture(UUID projectId, UUID founderId, String founderName) {
        this.projectId = projectId;
        this.founderId = founderId;
        this.founderName = founderName;
    }

    public void describe(String name, String tagline, String story, List<String> careers, VentureStage stage, String website,
                         String lookingFor) {
        this.name = name.trim();
        this.tagline = tagline.trim();
        this.story = story.trim();
        this.careers = careers == null || careers.isEmpty() ? null : String.join(",", careers);
        this.stage = stage;
        this.website = website == null || website.isBlank() ? null : website.trim();
        this.lookingFor = lookingFor == null || lookingFor.isBlank() ? null : lookingFor.trim();
        this.updatedAt = Instant.now();
    }

    public void fundingAsk(boolean seeking, Integer amount, String currency, String use) {
        this.seekingFunding = seeking;
        this.fundingAmount = seeking ? amount : null;
        this.fundingCurrency = seeking && amount != null ? currency : null;
        this.fundingUse = seeking && use != null && !use.isBlank() ? use.trim() : null;
        this.updatedAt = Instant.now();
    }

    public void setFounderName(String founderName) {
        this.founderName = founderName;
    }

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public UUID getFounderId() { return founderId; }
    public String getFounderName() { return founderName; }
    public String getName() { return name; }
    public String getTagline() { return tagline; }
    public String getStory() { return story; }
    public List<String> getCareers() { return careers == null || careers.isBlank() ? List.of() : List.of(careers.split(",")); }
    public VentureStage getStage() { return stage; }
    public String getWebsite() { return website; }
    public String getLookingFor() { return lookingFor; }
    public boolean isSeekingFunding() { return seekingFunding; }
    public Integer getFundingAmount() { return fundingAmount; }
    public String getFundingCurrency() { return fundingCurrency; }
    public String getFundingUse() { return fundingUse; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

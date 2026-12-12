package com.gummi.learning.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A new member asking a mentor for guidance, and, once accepted, the time they work together. */
@Entity
@Table(name = "learning_mentorships")
public class Mentorship {

    public enum Status { ASKED, ACTIVE, DECLINED, ENDED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID offerId;

    @Column(nullable = false)
    private UUID mentorId;

    @Column(length = 120)
    private String mentorName;

    @Column(nullable = false)
    private UUID menteeId;

    @Column(length = 120)
    private String menteeName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Column(nullable = false, length = 600)
    private String goal;

    private UUID proofId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.ASKED;

    @Column(nullable = false)
    private Instant askedAt = Instant.now();

    private Instant startedAt;

    private Instant endedAt;

    private UUID endedBy;

    /** The mentee's answer to "did it help?", once it ends. */
    private Boolean helpful;

    @Column(length = 400)
    private String thanks;

    @Column(nullable = false)
    private boolean thanksPublic;

    protected Mentorship() {
    }

    public Mentorship(MentorOffer offer, UUID menteeId, String menteeName, String goal, UUID proofId) {
        this.offerId = offer.getId();
        this.mentorId = offer.getMentorId();
        this.mentorName = offer.getMentorName();
        this.career = offer.getCareer();
        this.menteeId = menteeId;
        this.menteeName = menteeName;
        this.goal = goal.trim();
        this.proofId = proofId;
    }

    public void accept() {
        this.status = Status.ACTIVE;
        this.startedAt = Instant.now();
    }

    public void decline() {
        this.status = Status.DECLINED;
        this.endedAt = Instant.now();
    }

    public void end(UUID by) {
        this.status = Status.ENDED;
        this.endedAt = Instant.now();
        this.endedBy = by;
    }

    public void feedback(boolean helpful, String thanks, boolean thanksPublic) {
        this.helpful = helpful;
        this.thanks = thanks == null || thanks.isBlank() ? null : thanks.trim();
        this.thanksPublic = this.thanks != null && thanksPublic;
    }

    public boolean involves(UUID userId) {
        return mentorId.equals(userId) || menteeId.equals(userId);
    }

    public UUID getId() { return id; }
    public UUID getOfferId() { return offerId; }
    public UUID getMentorId() { return mentorId; }
    public String getMentorName() { return mentorName; }
    public UUID getMenteeId() { return menteeId; }
    public String getMenteeName() { return menteeName; }
    public CareerCategory getCareer() { return career; }
    public String getGoal() { return goal; }
    public UUID getProofId() { return proofId; }
    public Status getStatus() { return status; }
    public Instant getAskedAt() { return askedAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public UUID getEndedBy() { return endedBy; }
    public Boolean getHelpful() { return helpful; }
    public String getThanks() { return thanks; }
    public boolean isThanksPublic() { return thanksPublic; }

    @JsonIgnore
    public boolean isOpen() {
        return status == Status.ASKED || status == Status.ACTIVE;
    }
}

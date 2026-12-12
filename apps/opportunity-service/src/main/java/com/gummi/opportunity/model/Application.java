package com.gummi.opportunity.model;

import com.gummi.opportunity.dto.TrustSnapshot;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Someone asking for an opportunity, with the trust they had when they applied. */
@Entity
@Table(name = "applications", uniqueConstraints = @UniqueConstraint(columnNames = {"opportunityId", "applicantId"}))
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID opportunityId;

    @Column(nullable = false)
    private UUID applicantId;

    @Column(nullable = false, length = 120)
    private String applicantName;

    @Column(nullable = false, length = 1500)
    private String note;

    /** Up to three of the applicant's own proofs, comma-separated. */
    @Column(length = 120)
    private String proofIds;

    @Column(nullable = false)
    private Integer verifiedProofs;

    private Double collaborationScore;

    @Column(nullable = false)
    private Integer collaborationRatings;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant updatedAt = Instant.now();

    public UUID getId() {
        return id;
    }

    public UUID getOpportunityId() {
        return opportunityId;
    }

    public void setOpportunityId(UUID opportunityId) {
        this.opportunityId = opportunityId;
    }

    public UUID getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(UUID applicantId) {
        this.applicantId = applicantId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note.trim();
    }

    public List<String> getProofIds() {
        return proofIds == null || proofIds.isBlank() ? List.of() : Arrays.asList(proofIds.split(","));
    }

    public void setProofIds(List<UUID> ids) {
        this.proofIds = ids == null || ids.isEmpty()
                ? null
                : String.join(",", ids.stream().map(UUID::toString).toList());
    }

    public Integer getVerifiedProofs() {
        return verifiedProofs;
    }

    public Double getCollaborationScore() {
        return collaborationScore;
    }

    public Integer getCollaborationRatings() {
        return collaborationRatings;
    }

    public void recordTrust(TrustSnapshot trust) {
        this.verifiedProofs = trust.verifiedProofs();
        this.collaborationScore = trust.collaborationScore();
        this.collaborationRatings = trust.collaborationRatings();
    }

    /** The poster's next steps sent with an offer: contact details, start date, and so on. */
    @Column(length = 1000)
    private String offerMessage;

    /** Optional words from the poster when they pass, so the applicant learns something. */
    @Column(length = 600)
    private String declineNote;

    public String getDeclineNote() {
        return declineNote;
    }

    public void setDeclineNote(String declineNote) {
        this.declineNote = declineNote == null || declineNote.isBlank() ? null : declineNote.trim();
    }

    /** When the poster first saw the name: once shown, it stays shown, even if they later decline. */
    private Instant revealedAt;

    /** Posters read applications without names until they shortlist someone or make them an offer. */
    public boolean isRevealed() {
        return revealedAt != null || status == ApplicationStatus.SHORTLISTED || status == ApplicationStatus.OFFERED
                || status == ApplicationStatus.ACCEPTED;
    }

    public String getOfferMessage() {
        return offerMessage;
    }

    public void setOfferMessage(String offerMessage) {
        this.offerMessage = offerMessage == null || offerMessage.isBlank() ? null : offerMessage.trim();
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void moveTo(ApplicationStatus status) {
        if (revealedAt == null && (status == ApplicationStatus.SHORTLISTED || status == ApplicationStatus.OFFERED)) {
            revealedAt = Instant.now();
        }
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

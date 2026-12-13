package com.gummi.opportunity.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * What the poster thinks of one application: a 1–5 rating and a note. Only the poster ever sees it;
 * the applicant doesn't, and it never leaves the hiring desk.
 */
@Entity
@Table(name = "applicant_notes")
public class ApplicantNote {

    /** One note per application, so the application's id is the key. */
    @Id
    private UUID applicationId;

    @Column(nullable = false)
    private UUID posterId;

    private Integer rating;

    @Column(length = 1000)
    private String note;

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected ApplicantNote() {
    }

    public ApplicantNote(UUID applicationId, UUID posterId) {
        this.applicationId = applicationId;
        this.posterId = posterId;
    }

    public void update(Integer rating, String note) {
        this.rating = rating;
        this.note = note == null || note.isBlank() ? null : note.trim();
        this.updatedAt = Instant.now();
    }

    public boolean isEmpty() {
        return rating == null && note == null;
    }

    public UUID getApplicationId() { return applicationId; }
    public UUID getPosterId() { return posterId; }
    public Integer getRating() { return rating; }
    public String getNote() { return note; }
    public Instant getUpdatedAt() { return updatedAt; }
}

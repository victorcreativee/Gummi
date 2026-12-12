package com.gummi.learning.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A short note after mentor and mentee talk: what they covered and what comes next. Only the two of them see it. */
@Entity
@Table(name = "learning_mentor_checkins", indexes = @Index(columnList = "mentorshipId"))
public class MentorCheckIn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID mentorshipId;

    @Column(nullable = false)
    private UUID authorId;

    @Column(length = 120)
    private String authorName;

    @Column(nullable = false, length = 1000)
    private String note;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected MentorCheckIn() {
    }

    public MentorCheckIn(UUID mentorshipId, UUID authorId, String authorName, String note) {
        this.mentorshipId = mentorshipId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.note = note.trim();
    }

    public UUID getId() { return id; }
    public UUID getMentorshipId() { return mentorshipId; }
    public UUID getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}

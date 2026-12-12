package com.gummi.learning.model;

import jakarta.persistence.*;

import java.util.UUID;

/** One step on a path, in order. */
@Entity
@Table(name = "learning_path_steps")
public class PathStep {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID pathId;

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StepKind kind;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 600)
    private String detail;

    /** For CHALLENGE steps. */
    private UUID challengeId;

    /** For SESSION steps: the kind of session to attend. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SessionFormat format;

    protected PathStep() {
    }

    public PathStep(UUID pathId, int position, StepKind kind, String title, String detail, UUID challengeId, SessionFormat format) {
        this.pathId = pathId;
        this.position = position;
        this.kind = kind;
        this.title = title.trim();
        this.detail = detail == null || detail.isBlank() ? null : detail.trim();
        this.challengeId = challengeId;
        this.format = format;
    }

    public void revise(int position, StepKind kind, String title, String detail, UUID challengeId, SessionFormat format) {
        this.position = position;
        this.kind = kind;
        this.title = title.trim();
        this.detail = detail == null || detail.isBlank() ? null : detail.trim();
        this.challengeId = challengeId;
        this.format = format;
    }

    public UUID getId() { return id; }
    public UUID getPathId() { return pathId; }
    public int getPosition() { return position; }
    public StepKind getKind() { return kind; }
    public String getTitle() { return title; }
    public String getDetail() { return detail; }
    public UUID getChallengeId() { return challengeId; }
    public SessionFormat getFormat() { return format; }
}

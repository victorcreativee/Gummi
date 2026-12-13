package com.gummi.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A founder telling the world how the venture is going. Public, so momentum is part of the signal. */
@Entity
@Table(name = "venture_updates", indexes = @Index(columnList = "ventureId, postedAt"))
public class VentureUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID ventureId;

    @Column(nullable = false)
    private UUID authorId;

    @Column(nullable = false, length = 120)
    private String authorName;

    /** A one-line headline, e.g. "First 100 paying users". */
    @Column(nullable = false, length = 120)
    private String headline;

    @Column(nullable = false, length = 2000)
    private String body;

    /** The stage when this was written, so the timeline shows how the venture moved. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VentureStage stage;

    @Column(nullable = false)
    private Instant postedAt = Instant.now();

    protected VentureUpdate() {
    }

    public VentureUpdate(UUID ventureId, UUID authorId, String authorName, String headline, String body, VentureStage stage) {
        this.ventureId = ventureId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.headline = headline;
        this.body = body;
        this.stage = stage;
    }

    public UUID getId() { return id; }
    public UUID getVentureId() { return ventureId; }
    public UUID getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public String getHeadline() { return headline; }
    public String getBody() { return body; }
    public VentureStage getStage() { return stage; }
    public Instant getPostedAt() { return postedAt; }
}

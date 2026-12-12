package com.gummi.user.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Someone telling Gummi that a piece of work, a service or a person isn't right. */
@Entity
@Table(name = "reports")
public class Report {

    public enum Target { PROOF, SERVICE, PERSON, COMMUNITY, COMMUNITY_POST }

    public enum Reason { FAKE_WORK, COPIED, ABUSE, SPAM, OTHER }

    public enum Status { OPEN, ACTED, DISMISSED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Target targetType;

    @Column(nullable = false)
    private UUID targetId;

    /** Who the report is about, when that's known: the owner of the work or service. */
    private UUID targetOwnerId;

    @Column(nullable = false, length = 200)
    private String targetTitle;

    /** Where on Gummi the reported thing is, for things without a page of their own. */
    @Column(length = 300)
    private String targetLink;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Reason reason;

    @Column(length = 1000)
    private String note;

    @Column(nullable = false)
    private UUID reporterId;

    @Column(nullable = false, length = 120)
    private String reporterName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.OPEN;

    @Column(length = 1000)
    private String resolution;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant resolvedAt;

    protected Report() {
    }

    public Report(Target targetType, UUID targetId, UUID targetOwnerId, String targetTitle, Reason reason, String note,
                  UUID reporterId, String reporterName) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.targetOwnerId = targetOwnerId;
        this.targetTitle = targetTitle;
        this.reason = reason;
        this.note = note;
        this.reporterId = reporterId;
        this.reporterName = reporterName;
    }

    public void linkTo(String path) {
        this.targetLink = path;
    }

    public void resolve(Status status, String resolution) {
        this.status = status;
        this.resolution = resolution;
        this.resolvedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Target getTargetType() { return targetType; }
    public UUID getTargetId() { return targetId; }
    public UUID getTargetOwnerId() { return targetOwnerId; }
    public String getTargetTitle() { return targetTitle; }
    public String getTargetLink() { return targetLink; }
    public Reason getReason() { return reason; }
    public String getNote() { return note; }
    public UUID getReporterId() { return reporterId; }
    public String getReporterName() { return reporterName; }
    public Status getStatus() { return status; }
    public String getResolution() { return resolution; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getResolvedAt() { return resolvedAt; }
}

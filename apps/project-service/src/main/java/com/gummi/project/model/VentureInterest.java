package com.gummi.project.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A Partner, Organization or Expert telling the founders they'd like to help. Only founders see these. */
@Entity
@Table(name = "venture_interests", uniqueConstraints = @UniqueConstraint(columnNames = {"ventureId", "fromId"}))
public class VentureInterest {

    public enum Kind { FUNDING, MENTORING, PARTNERSHIP, HIRING_THEM }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID ventureId;

    @Column(nullable = false)
    private UUID fromId;

    @Column(length = 120)
    private String fromName;

    @Column(length = 20)
    private String fromRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Kind kind;

    @Column(nullable = false, length = 1000)
    private String note;

    @Column(nullable = false)
    private Instant sentAt = Instant.now();

    protected VentureInterest() {
    }

    public VentureInterest(UUID ventureId, UUID fromId) {
        this.ventureId = ventureId;
        this.fromId = fromId;
    }

    public void say(String fromName, String fromRole, Kind kind, String note) {
        this.fromName = fromName;
        this.fromRole = fromRole;
        this.kind = kind;
        this.note = note.trim();
        this.sentAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getVentureId() { return ventureId; }
    public UUID getFromId() { return fromId; }
    public String getFromName() { return fromName; }
    public String getFromRole() { return fromRole; }
    public Kind getKind() { return kind; }
    public String getNote() { return note; }
    public Instant getSentAt() { return sentAt; }
}

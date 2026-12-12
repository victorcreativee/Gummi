package com.gummi.project.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** A founder. Teammates from the project are invited and only listed once they say yes. */
@Entity
@Table(name = "venture_members", uniqueConstraints = @UniqueConstraint(columnNames = {"ventureId", "userId"}))
public class VentureMember {

    public enum Status { INVITED, ACCEPTED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID ventureId;

    @Column(nullable = false)
    private UUID userId;

    @Column(length = 120)
    private String name;

    /** What they do, e.g. "Co-founder, design". */
    @Column(nullable = false, length = 80)
    private String role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    private Instant joinedAt;

    protected VentureMember() {
    }

    public VentureMember(UUID ventureId, UUID userId, String name, String role, Status status) {
        this.ventureId = ventureId;
        this.userId = userId;
        this.name = name;
        this.role = role.trim();
        this.status = status;
        if (status == Status.ACCEPTED) this.joinedAt = Instant.now();
    }

    public void accept(String name) {
        this.status = Status.ACCEPTED;
        this.name = name;
        this.joinedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getVentureId() { return ventureId; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public String getRole() { return role; }
    public Status getStatus() { return status; }
    public Instant getJoinedAt() { return joinedAt; }
}

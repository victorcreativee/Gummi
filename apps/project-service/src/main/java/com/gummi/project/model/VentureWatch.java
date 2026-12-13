package com.gummi.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * A Partner, Organization or Expert keeping an eye on a venture. Founders see how many people watch,
 * never who: reaching out is what the interest form is for.
 */
@Entity
@Table(name = "venture_watches", uniqueConstraints = @UniqueConstraint(columnNames = {"ventureId", "userId"}))
public class VentureWatch {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID ventureId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private Instant since = Instant.now();

    /** When they last opened their scouting page; updates after this count as new. */
    @Column(nullable = false)
    private Instant seenAt = Instant.now();

    protected VentureWatch() {
    }

    public VentureWatch(UUID ventureId, UUID userId) {
        this.ventureId = ventureId;
        this.userId = userId;
    }

    public void seen(Instant at) {
        this.seenAt = at;
    }

    public UUID getVentureId() { return ventureId; }
    public UUID getUserId() { return userId; }
    public Instant getSince() { return since; }
    public Instant getSeenAt() { return seenAt; }
}

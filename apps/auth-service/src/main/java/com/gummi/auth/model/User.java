package com.gummi.auth.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Role role = Role.MEMBER;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    /** Set by an admin. A suspended account can't log in. */
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean suspended;

    /** Login tokens issued before this no longer work: set by "sign out everywhere" and password changes. */
    private Instant sessionsValidAfter;

    private Instant passwordChangedAt;

    public UUID getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email.toLowerCase().trim();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public void setSuspended(boolean suspended) {
        this.suspended = suspended;
    }

    public Instant getSessionsValidAfter() {
        return sessionsValidAfter;
    }

    public Instant getPasswordChangedAt() {
        return passwordChangedAt;
    }

    /** Ends every session so far. Whole seconds, because a token's issue time is in whole seconds. */
    public void endSessions(Instant now) {
        this.sessionsValidAfter = now.truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
    }

    public void passwordChanged(String newHash, Instant now) {
        this.passwordHash = newHash;
        this.passwordChangedAt = now;
        endSessions(now);
    }
}

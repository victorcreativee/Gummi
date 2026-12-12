package com.gummi.user.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Two people talking. Stored once per pair, with the lower id first, whoever wrote first. */
@Entity
@Table(name = "conversations", uniqueConstraints = @UniqueConstraint(columnNames = {"userA", "userB"}))
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userA;

    @Column(nullable = false)
    private UUID userB;

    @Column(nullable = false, length = 120)
    private String nameA;

    @Column(nullable = false, length = 120)
    private String nameB;

    /** Who started it, for the daily limit on new conversations. */
    @Column(nullable = false)
    private UUID startedBy;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant lastMessageAt;

    private UUID lastSenderId;

    @Column(length = 140)
    private String preview;

    private Instant readAtA;

    private Instant readAtB;

    @Column(nullable = false)
    private boolean blockedByA;

    @Column(nullable = false)
    private boolean blockedByB;

    protected Conversation() {
    }

    public Conversation(UUID one, String oneName, UUID two, String twoName, UUID startedBy) {
        boolean oneFirst = one.toString().compareTo(two.toString()) < 0;
        this.userA = oneFirst ? one : two;
        this.userB = oneFirst ? two : one;
        this.nameA = oneFirst ? oneName : twoName;
        this.nameB = oneFirst ? twoName : oneName;
        this.startedBy = startedBy;
    }

    public static UUID[] pair(UUID one, UUID two) {
        return one.toString().compareTo(two.toString()) < 0 ? new UUID[]{one, two} : new UUID[]{two, one};
    }

    public boolean involves(UUID userId) {
        return userA.equals(userId) || userB.equals(userId);
    }

    public UUID other(UUID userId) {
        return userA.equals(userId) ? userB : userA;
    }

    public String otherName(UUID userId) {
        return userA.equals(userId) ? nameB : nameA;
    }

    public void rename(UUID userId, String name) {
        if (name == null || name.isBlank()) return;
        if (userA.equals(userId)) nameA = name.trim();
        else if (userB.equals(userId)) nameB = name.trim();
    }

    /** True if the other person had nothing unread here, so this message is worth a notification. */
    public boolean record(UUID senderId, String body, Instant at) {
        boolean wasQuiet = !isUnreadFor(other(senderId));
        this.lastMessageAt = at;
        this.lastSenderId = senderId;
        this.preview = body.length() > 140 ? body.substring(0, 139) + "…" : body;
        markRead(senderId, at);
        return wasQuiet;
    }

    public void markRead(UUID userId, Instant at) {
        if (userA.equals(userId)) readAtA = at;
        else if (userB.equals(userId)) readAtB = at;
    }

    public boolean isUnreadFor(UUID userId) {
        if (lastMessageAt == null || userId.equals(lastSenderId)) return false;
        Instant read = userA.equals(userId) ? readAtA : readAtB;
        return read == null || read.isBefore(lastMessageAt);
    }

    public void setBlocked(UUID byUserId, boolean blocked) {
        if (userA.equals(byUserId)) blockedByA = blocked;
        else if (userB.equals(byUserId)) blockedByB = blocked;
    }

    public boolean isBlockedBy(UUID userId) {
        return userA.equals(userId) ? blockedByA : userB.equals(userId) && blockedByB;
    }

    public UUID getId() {
        return id;
    }

    public Instant getLastMessageAt() {
        return lastMessageAt;
    }

    public String getPreview() {
        return preview;
    }

    public UUID getLastSenderId() {
        return lastSenderId;
    }
}

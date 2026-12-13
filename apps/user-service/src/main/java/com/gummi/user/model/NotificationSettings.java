package com.gummi.user.model;

import jakarta.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * What someone has quietened. Quiet notifications are still kept, already read, so nothing is lost;
 * they just don't count as new.
 */
@Entity
@Table(name = "notification_settings")
public class NotificationSettings {

    public static final int MAX_MUTED_COMMUNITIES = 50;

    @Id
    private UUID userId;

    /** Comma-separated NotificationKind names. */
    @Column(length = 200)
    private String quietKinds;

    /** Comma-separated community ids. */
    @Column(length = 2000)
    private String mutedCommunities;

    protected NotificationSettings() {
    }

    public NotificationSettings(UUID userId) {
        this.userId = userId;
    }

    public UUID getUserId() { return userId; }

    public Set<NotificationKind> quietKinds() {
        if (quietKinds == null || quietKinds.isBlank()) return EnumSet.noneOf(NotificationKind.class);
        return Arrays.stream(quietKinds.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(NotificationKind::valueOf).collect(Collectors.toCollection(() -> EnumSet.noneOf(NotificationKind.class)));
    }

    public void setQuiet(NotificationKind kind, boolean quiet) {
        Set<NotificationKind> kinds = quietKinds();
        if (quiet) kinds.add(kind); else kinds.remove(kind);
        this.quietKinds = kinds.stream().map(Enum::name).collect(Collectors.joining(","));
    }

    public Set<UUID> mutedCommunities() {
        if (mutedCommunities == null || mutedCommunities.isBlank()) return new LinkedHashSet<>();
        return Arrays.stream(mutedCommunities.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(UUID::fromString).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public void setCommunityMuted(UUID communityId, boolean muted) {
        Set<UUID> ids = mutedCommunities();
        if (muted) {
            if (!ids.contains(communityId) && ids.size() >= MAX_MUTED_COMMUNITIES) {
                throw new IllegalArgumentException("You've muted " + MAX_MUTED_COMMUNITIES + " communities. Unmute one first.");
            }
            ids.add(communityId);
        } else {
            ids.remove(communityId);
        }
        this.mutedCommunities = ids.stream().map(UUID::toString).collect(Collectors.joining(","));
    }

    /** Whether a notification with this link should arrive quietly. */
    public boolean isQuiet(String link) {
        NotificationKind kind = NotificationKind.of(link);
        if (kind == null) return false;
        if (quietKinds().contains(kind)) return true;
        if (kind == NotificationKind.COMMUNITIES && link.startsWith("/communities/")) {
            String id = link.substring("/communities/".length()).split("[/?#]")[0];
            try {
                return !id.isEmpty() && mutedCommunities().contains(UUID.fromString(id));
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        return false;
    }
}

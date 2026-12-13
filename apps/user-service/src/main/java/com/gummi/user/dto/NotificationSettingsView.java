package com.gummi.user.dto;

import java.util.List;
import java.util.UUID;

/** What someone sees on their notification settings page. */
public record NotificationSettingsView(List<Kind> kinds, List<Muted> mutedCommunities) {

    public record Kind(String kind, String label, String detail, boolean on) {
    }

    public record Muted(UUID communityId, String name) {
    }
}

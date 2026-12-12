package com.gummi.opportunity.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A poster's shortlists and the invitations they've sent. Private to them. */
public record MyTalent(List<ListView> lists, List<InviteView> invites, int invitesLeftToday) {

    public record ListView(UUID id, String name, Instant createdAt, List<PickView> picks) {
    }

    public record PickView(UUID userId, String name, String note, Instant addedAt) {
    }

    /** applied: they went on to apply. Their application is still reviewed blind. */
    public record InviteView(UUID opportunityId, String opportunityTitle, UUID userId, Instant sentAt, boolean applied) {
    }
}

package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.ApplicationStatus;
import com.gummi.opportunity.model.OpportunityType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everything a poster is hiring for, on one page. Private to them. */
public record HiringDesk(Totals totals, List<Role> roles, List<Attention> attention, List<Interview> interviews) {

    /**
     * An interview being set up with someone on the shortlist, soonest first. state: BOOKED (a time is
     * picked; at is set), WAITING (times sent, no pick yet), ASKED (they asked for other times).
     */
    public record Interview(UUID applicationId, UUID opportunityId, String opportunityTitle, String name,
                            String state, Instant at, String where, String note) {
    }


    /** hires: offers accepted in the last 90 days. */
    public record Totals(int openRoles, int activeCandidates, int waitingOnYou, int hires) {
    }

    /** One opportunity: how many people are at each stage, and how invitations turned out. */
    public record Role(UUID id, String title, OpportunityType type, boolean closed, Instant createdAt,
                       Map<ApplicationStatus, Integer> stages, int invitesSent, int invitesApplied) {
    }

    /**
     * Someone who has waited too long. label is "Applicant 3" until the poster shortlists them, as on
     * the opportunity page. reason: NEW (no first decision), OFFER (no reply to an offer), STALLED (shortlisted, not moved),
     * TIMES (they asked for other interview times), INTERVIEWED (interviewed 5+ days ago, no decision).
     */
    public record Attention(UUID applicationId, UUID opportunityId, String opportunityTitle, String label,
                            ApplicationStatus status, String reason, long days, Integer rating) {
    }
}

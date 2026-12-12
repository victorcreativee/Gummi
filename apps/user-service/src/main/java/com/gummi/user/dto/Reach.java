package com.gummi.user.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who has been looking at someone's work, for their eyes only. Counts are of signed-in people
 * and never name anyone. Windows are the last 30 days against the 30 before.
 */
public record Reach(
        int profileViewers, int profileViewersBefore,
        int proofViews, int proofViewsBefore,
        Map<String, Integer> viewersByRole,
        List<Week> weeks,
        List<ProofCount> topProofs,
        Hiring hiring) {

    /** Distinct people who looked at anything that week. */
    public record Week(LocalDate start, int viewers) {
    }

    public record ProofCount(UUID proofId, int views) {
    }

    /** null when the opportunity service couldn't be reached. */
    public record Hiring(long shortlistedBy, long invites, long appliedAfterInvite) {
    }
}

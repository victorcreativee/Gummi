package com.gummi.opportunity.dto;

import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.ApplicationStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * An application as the poster sees it. Until they shortlist someone it's judged on the work alone:
 * no name, no profile link, and proofs described without links, since a proof page names its owner.
 */
public record ReviewedApplication(
        UUID id,
        UUID opportunityId,
        String label,
        boolean revealed,
        UUID applicantId,
        String applicantName,
        String note,
        List<Evidence> proofs,
        Integer verifiedProofs,
        Double collaborationScore,
        Integer collaborationRatings,
        ApplicationStatus status,
        String offerMessage,
        String declineNote,
        List<Instant> interviewOptions,
        String interviewWhere,
        Instant interviewAt,
        String interviewAskedOther,
        Instant createdAt,
        Instant updatedAt
) {

    /** One attached proof: what it is and whether it's verified. The id only once the name is shown. */
    public record Evidence(UUID id, String title, String career, String tools, boolean verified) {
    }

    public static ReviewedApplication of(Application a, int number, List<Evidence> proofs) {
        boolean shown = a.isRevealed();
        List<Evidence> visible = shown ? proofs
                : proofs.stream().map(e -> new Evidence(null, e.title(), e.career(), e.tools(), e.verified())).toList();
        return new ReviewedApplication(a.getId(), a.getOpportunityId(), "Applicant " + number, shown,
                shown ? a.getApplicantId() : null, shown ? a.getApplicantName() : null, a.getNote(), visible,
                a.getVerifiedProofs(), a.getCollaborationScore(), a.getCollaborationRatings(), a.getStatus(),
                a.getOfferMessage(), a.getDeclineNote(), a.getInterviewOptions(), a.getInterviewWhere(),
                a.getInterviewAt(), a.getInterviewAskedOther(), a.getCreatedAt(), a.getUpdatedAt());
    }
}

package com.gummi.ai.dto;

import com.gummi.ai.model.AssessmentStatus;
import com.gummi.ai.model.CareerCategory;

import java.time.Instant;
import java.util.List;

/** The owner's private view: where they stand in each career. */
public record ProfessionalStanding(int proofsNeeded, List<Career> careers) {

    public record Career(
            CareerCategory career,
            int proofs,
            boolean professional,
            AssessmentStatus status,
            ProfessionalReading reading,
            Instant tryAgainFrom,
            boolean writeUpPassed,
            List<Work> work,
            String ownershipCode,
            String ownershipLink,
            boolean ownershipVerified,
            boolean testPassed,
            Instant testTryAgainFrom
    ) {
    }

    public record Work(String id, String title, String link) {
    }
}

package com.gummi.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.gummi.ai.model.EvidenceStrength;

import java.util.List;

/** The shape Claude must answer in. The schema is derived from this record. */
public record FirstRead(
        @JsonPropertyDescription("How well the submission evidences the work: STRONG, ADEQUATE or THIN.")
        EvidenceStrength evidence,

        @JsonPropertyDescription("Two or three plain sentences on what was built and how well the submission shows it.")
        String summary,

        @JsonPropertyDescription("Up to three specific things the submission does well, each one short sentence.")
        List<String> strengths,

        @JsonPropertyDescription("Up to three specific things that are missing or unclear, each one short sentence.")
        List<String> gaps,

        @JsonPropertyDescription("Up to three concrete things a human reviewer should check, such as opening the link or asking about a decision.")
        List<String> reviewerChecks
) {
}

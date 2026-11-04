package com.gummi.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.gummi.ai.model.EvidenceStrength;

import java.util.List;

/** The shape Claude must answer in. The schema is derived from this record. */
public record SkillReading(
        @JsonPropertyDescription("Two or three plain sentences on what this person's work shows overall, addressed to them as you.")
        String overall,

        @JsonPropertyDescription("One entry for each skill listed, in the same order, using the skill's exact name.")
        List<SkillJudgement> skills
) {
    public record SkillJudgement(
            @JsonPropertyDescription("The skill's exact name, as listed.")
            String skill,

            @JsonPropertyDescription("How convincingly the work demonstrates this skill: STRONG, ADEQUATE or THIN. Use THIN when the work doesn't show it.")
            EvidenceStrength evidence,

            @JsonPropertyDescription("One or two sentences on what the work shows about this skill, naming the proof.")
            String finding,

            @JsonPropertyDescription("One concrete thing to do next to show this skill better.")
            String nextStep
    ) {
    }
}

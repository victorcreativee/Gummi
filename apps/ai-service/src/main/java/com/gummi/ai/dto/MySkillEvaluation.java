package com.gummi.ai.dto;

import com.gummi.ai.model.AssessmentStatus;

import java.time.Instant;

/**
 * The owner's view of their AI evaluation. {@code available} is false until an API key is set;
 * {@code current} is false when their skills or proofs changed since it was written.
 */
public record MySkillEvaluation(
        boolean available,
        AssessmentStatus status,
        SkillReading reading,
        boolean current,
        Instant completedAt
) {
}

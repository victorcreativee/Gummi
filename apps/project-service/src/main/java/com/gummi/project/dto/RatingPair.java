package com.gummi.project.dto;

import java.util.UUID;

/** Who has rated whom on a project; the scores themselves stay private. */
public record RatingPair(UUID raterId, UUID rateeId) {
}

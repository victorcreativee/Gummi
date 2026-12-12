package com.gummi.learning.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Public: a host's record of teaching, from sessions that happened and what attendees said. */
public record TeachingRecord(UUID hostId, int sessionsTaught, int peopleTaught, Double average, int ratingCount,
                             List<Thanks> comments) {

    public record Thanks(String firstName, int rating, String comment, String sessionTitle, Instant createdAt) {
    }
}

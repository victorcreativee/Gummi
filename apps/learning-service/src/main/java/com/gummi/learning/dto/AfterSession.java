package com.gummi.learning.dto;

import java.time.Instant;
import java.util.List;

/**
 * What a host or attendee sees once a session is done.
 * host: feedback is filled (without names); attendee: mine is theirs.
 */
public record AfterSession(boolean host, boolean ended, boolean canRate, boolean canFollowUp,
                           Note note, Mine mine, Double average, List<Rating> feedback) {

    public record Note(String body, Instant sentAt, Instant editedAt) {
    }

    public record Mine(int rating, String comment, boolean shared) {
    }

    /** For the host: no name, no id. */
    public record Rating(int rating, String comment, Instant createdAt) {
    }
}

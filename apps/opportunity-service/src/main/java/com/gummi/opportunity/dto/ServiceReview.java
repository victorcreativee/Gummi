package com.gummi.opportunity.dto;

import java.time.Instant;

/** What a buyer said after a finished request. Public, like any review. */
public record ServiceReview(String clientName, int rating, String review, Instant at) {
}

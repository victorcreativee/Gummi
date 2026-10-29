package com.gummi.opportunity.dto;

/** The trust signals opportunities are unlocked by, read from the services that own them. */
public record TrustSnapshot(int verifiedProofs, Double collaborationScore, int collaborationRatings) {
}

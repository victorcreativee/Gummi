package com.gummi.project.dto;

/** A person's collaboration reputation, averaged over every teammate rating they've received. */
public record Reputation(
        int ratingCount,
        int projectCount,
        Double reliability,
        Double contribution,
        Double communication,
        Double delivery,
        Double overall
) {
}

package com.gummi.proof.dto;

import java.util.UUID;

/** How much proof someone has shared, and how much of it peers and Experts verified. */
public record ProofStats(UUID userId, long proofCount, long verifiedCount) {
}

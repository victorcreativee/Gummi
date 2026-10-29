package com.gummi.proof.service;

import com.gummi.proof.model.ProofReview;
import com.gummi.proof.model.ProofStatus;

import java.util.List;

/**
 * How feedback becomes trust. Expert reviews count double; a proof is verified once it
 * averages at least 3.5 / 5 with either one Expert review or three peer reviews behind it.
 */
public final class VerificationPolicy {

    public static final String PENDING = "PENDING_REVIEW";
    public static final String IN_REVIEW = "IN_REVIEW";
    public static final String VERIFIED = "VERIFIED";

    static final double VERIFIED_AVERAGE = 3.5;
    static final int PEER_REVIEWS_NEEDED = 3;

    private VerificationPolicy() {
    }

    public record Verdict(int score, String reviewStatus, ProofStatus status) {
    }

    public static Verdict evaluate(List<ProofReview> reviews) {
        if (reviews.isEmpty()) {
            return new Verdict(0, PENDING, ProofStatus.SUBMITTED);
        }

        double weightedSum = 0;
        int totalWeight = 0;
        boolean hasExpert = false;

        for (ProofReview review : reviews) {
            int weight = review.isExpert() ? 2 : 1;
            double mean = (review.getQuality() + review.getExecution() + review.getOriginality()) / 3.0;
            weightedSum += mean * weight;
            totalWeight += weight;
            hasExpert |= review.isExpert();
        }

        double average = weightedSum / totalWeight;
        int score = (int) Math.round(average / 5 * 100);
        boolean enoughVoices = hasExpert || reviews.size() >= PEER_REVIEWS_NEEDED;

        if (enoughVoices && average >= VERIFIED_AVERAGE) {
            return new Verdict(score, VERIFIED, ProofStatus.VERIFIED);
        }
        return new Verdict(score, IN_REVIEW, ProofStatus.UNDER_REVIEW);
    }
}

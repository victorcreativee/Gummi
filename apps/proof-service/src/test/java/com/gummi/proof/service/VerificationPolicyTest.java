package com.gummi.proof.service;

import com.gummi.proof.model.ProofReview;
import com.gummi.proof.model.ProofStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VerificationPolicyTest {

    private static ProofReview review(String role, int quality, int execution, int originality) {
        ProofReview review = new ProofReview();
        review.setReviewerRole(role);
        review.setQuality(quality);
        review.setExecution(execution);
        review.setOriginality(originality);
        return review;
    }

    @Test
    void noReviewsIsPending() {
        var verdict = VerificationPolicy.evaluate(List.of());
        assertEquals(0, verdict.score());
        assertEquals(VerificationPolicy.PENDING, verdict.reviewStatus());
        assertEquals(ProofStatus.SUBMITTED, verdict.status());
    }

    @Test
    void onePeerReviewIsNotEnoughToVerify() {
        var verdict = VerificationPolicy.evaluate(List.of(review("MEMBER", 5, 5, 5)));
        assertEquals(100, verdict.score());
        assertEquals(VerificationPolicy.IN_REVIEW, verdict.reviewStatus());
    }

    @Test
    void threeGoodPeerReviewsVerify() {
        var verdict = VerificationPolicy.evaluate(List.of(
                review("MEMBER", 4, 4, 4),
                review("MEMBER", 4, 3, 4),
                review("MEMBER", 4, 4, 3)
        ));
        assertEquals(VerificationPolicy.VERIFIED, verdict.reviewStatus());
        assertEquals(ProofStatus.VERIFIED, verdict.status());
    }

    @Test
    void oneGoodExpertReviewVerifies() {
        var verdict = VerificationPolicy.evaluate(List.of(review("EXPERT", 4, 4, 4)));
        assertEquals(80, verdict.score());
        assertEquals(VerificationPolicy.VERIFIED, verdict.reviewStatus());
    }

    @Test
    void expertReviewsCountDouble() {
        // (5 * 2 + 2 * 1) / 3 = 4.0 -> 80
        var verdict = VerificationPolicy.evaluate(List.of(
                review("EXPERT", 5, 5, 5),
                review("MEMBER", 2, 2, 2)
        ));
        assertEquals(80, verdict.score());
        assertEquals(VerificationPolicy.VERIFIED, verdict.reviewStatus());
    }

    @Test
    void lowAverageStaysInReviewEvenWithAnExpert() {
        var verdict = VerificationPolicy.evaluate(List.of(review("EXPERT", 3, 3, 3)));
        assertEquals(60, verdict.score());
        assertEquals(VerificationPolicy.IN_REVIEW, verdict.reviewStatus());
        assertEquals(ProofStatus.UNDER_REVIEW, verdict.status());
    }
}

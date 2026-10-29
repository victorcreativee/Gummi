package com.gummi.proof.service;

import com.gummi.proof.dto.CreateReviewRequest;
import com.gummi.proof.model.ProofReview;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.repository.ProofReviewRepository;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ProofReviewService {

    private static final Set<String> REVIEWER_ROLES = Set.of("MEMBER", "EXPERT");

    private final ProofReviewRepository reviewRepository;
    private final ProofSubmissionRepository proofRepository;

    public ProofReviewService(ProofReviewRepository reviewRepository, ProofSubmissionRepository proofRepository) {
        this.reviewRepository = reviewRepository;
        this.proofRepository = proofRepository;
    }

    @Transactional
    public ProofReview createReview(UUID proofId, CreateReviewRequest request) {
        ProofSubmission proof = proofRepository.findById(proofId).orElseThrow(ProofNotFoundException::new);

        if (!REVIEWER_ROLES.contains(request.getReviewerRole())) {
            throw new NotAllowedException("Reviews come from Members and Experts.");
        }
        if (proof.getUserId().equals(request.getReviewerId())) {
            throw new NotAllowedException("You can't review your own proof.");
        }
        if (reviewRepository.existsByProofIdAndReviewerId(proofId, request.getReviewerId())) {
            throw new NotAllowedException("You've already reviewed this proof.");
        }

        ProofReview review = new ProofReview();
        review.setProofId(proofId);
        review.setReviewerId(request.getReviewerId());
        review.setReviewerName(clean(request.getReviewerName(), "GUMMI member"));
        review.setReviewerRole(request.getReviewerRole());
        review.setQuality(request.getQuality());
        review.setExecution(request.getExecution());
        review.setOriginality(request.getOriginality());
        review.setStrengths(request.getStrengths().trim());
        review.setSuggestions(clean(request.getSuggestions(), null));
        ProofReview saved = reviewRepository.save(review);

        List<ProofReview> reviews = reviewRepository.findByProofIdOrderByCreatedAtDesc(proofId);
        proof.applyVerdict(VerificationPolicy.evaluate(reviews), reviews.size(), saved.getReviewerId(), saved.getCreatedAt());
        proofRepository.save(proof);

        return saved;
    }

    public List<ProofReview> getReviews(UUID proofId) {
        return reviewRepository.findByProofIdOrderByCreatedAtDesc(proofId);
    }

    public List<ProofSubmission> getReviewQueue(UUID userId, int limit) {
        return proofRepository.findReviewQueue(userId, PageRequest.of(0, Math.min(Math.max(limit, 1), 20)));
    }

    private String clean(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}

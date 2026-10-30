package com.gummi.proof.repository;

import com.gummi.proof.model.ProofReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProofReviewRepository extends JpaRepository<ProofReview, UUID> {
    List<ProofReview> findByProofIdOrderByCreatedAtDesc(UUID proofId);
    boolean existsByProofIdAndReviewerId(UUID proofId, UUID reviewerId);

    void deleteByProofId(UUID proofId);
}

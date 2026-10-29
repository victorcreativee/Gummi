package com.gummi.ai.repository;

import com.gummi.ai.model.ProofAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProofAssessmentRepository extends JpaRepository<ProofAssessment, UUID> {

    Optional<ProofAssessment> findByProofId(UUID proofId);
}

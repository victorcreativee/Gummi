package com.gummi.ai.repository;

import com.gummi.ai.model.SkillEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SkillEvaluationRepository extends JpaRepository<SkillEvaluation, UUID> {

    Optional<SkillEvaluation> findByUserId(UUID userId);
}

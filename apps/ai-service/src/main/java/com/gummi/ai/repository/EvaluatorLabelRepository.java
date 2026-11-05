package com.gummi.ai.repository;

import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.EvaluatorLabel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EvaluatorLabelRepository extends JpaRepository<EvaluatorLabel, UUID> {

    List<EvaluatorLabel> findByCareer(CareerCategory career);

    boolean existsByEvaluationIdAndExpertId(UUID evaluationId, UUID expertId);
}

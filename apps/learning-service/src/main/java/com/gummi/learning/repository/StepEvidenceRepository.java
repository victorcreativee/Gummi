package com.gummi.learning.repository;

import com.gummi.learning.model.StepEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StepEvidenceRepository extends JpaRepository<StepEvidence, UUID> {

    List<StepEvidence> findByUserIdAndStepIdIn(UUID userId, Collection<UUID> stepIds);

    Optional<StepEvidence> findByStepIdAndUserId(UUID stepId, UUID userId);

    void deleteByStepIdIn(Collection<UUID> stepIds);
}

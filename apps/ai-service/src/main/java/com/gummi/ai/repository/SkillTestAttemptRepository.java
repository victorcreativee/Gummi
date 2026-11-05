package com.gummi.ai.repository;

import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.SkillTestAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SkillTestAttemptRepository extends JpaRepository<SkillTestAttempt, UUID> {

    Optional<SkillTestAttempt> findFirstByUserIdAndCareerOrderByStartedAtDesc(UUID userId, CareerCategory career);
}

package com.gummi.learning.repository;

import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.LearningPath;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface LearningPathRepository extends JpaRepository<LearningPath, UUID> {

    List<LearningPath> findByPublishedTrueOrderByUpdatedAtDesc();

    List<LearningPath> findByPublishedTrueAndCareerOrderByUpdatedAtDesc(CareerCategory career);

    List<LearningPath> findByCreatorIdOrderByUpdatedAtDesc(UUID creatorId);

    List<LearningPath> findByIdIn(Collection<UUID> ids);
}

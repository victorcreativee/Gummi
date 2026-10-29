package com.gummi.project.repository;

import com.gummi.project.model.TeammateRating;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeammateRatingRepository extends JpaRepository<TeammateRating, UUID> {

    List<TeammateRating> findByProjectId(UUID projectId);

    List<TeammateRating> findByRateeId(UUID rateeId);

    boolean existsByProjectIdAndRaterIdAndRateeId(UUID projectId, UUID raterId, UUID rateeId);
}

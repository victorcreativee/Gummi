package com.gummi.learning.repository;

import com.gummi.learning.model.PathFollow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PathFollowRepository extends JpaRepository<PathFollow, UUID> {

    Optional<PathFollow> findByPathIdAndUserId(UUID pathId, UUID userId);

    List<PathFollow> findByUserIdOrderByStartedAtDesc(UUID userId);

    @Query("select f.pathId, count(f) from PathFollow f group by f.pathId")
    List<Object[]> countByPath();
}

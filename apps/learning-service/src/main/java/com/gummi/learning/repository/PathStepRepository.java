package com.gummi.learning.repository;

import com.gummi.learning.model.PathStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface PathStepRepository extends JpaRepository<PathStep, UUID> {

    List<PathStep> findByPathIdOrderByPositionAsc(UUID pathId);

    void deleteByPathId(UUID pathId);

    @Query("select s.pathId, count(s) from PathStep s group by s.pathId")
    List<Object[]> countByPath();
}

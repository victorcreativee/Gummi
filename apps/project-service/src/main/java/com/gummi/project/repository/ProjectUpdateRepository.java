package com.gummi.project.repository;

import com.gummi.project.model.ProjectUpdate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProjectUpdateRepository extends JpaRepository<ProjectUpdate, UUID> {

    List<ProjectUpdate> findTop100ByProjectIdOrderByCreatedAtDesc(UUID projectId);

    long countByProjectIdAndAuthorIdAndCreatedAtAfter(UUID projectId, UUID authorId, Instant since);
}

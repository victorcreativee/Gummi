package com.gummi.project.repository;

import com.gummi.project.model.ProjectTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProjectTaskRepository extends JpaRepository<ProjectTask, UUID> {

    List<ProjectTask> findByProjectIdOrderByCreatedAtAsc(UUID projectId);

    long countByProjectIdAndStatusNot(UUID projectId, ProjectTask.Status status);
}

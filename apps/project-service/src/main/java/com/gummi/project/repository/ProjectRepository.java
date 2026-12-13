package com.gummi.project.repository;

import com.gummi.project.model.Project;
import com.gummi.project.model.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    List<Project> findAllByOrderByCreatedAtDesc();

    List<Project> findByStatusOrderByCreatedAtDesc(ProjectStatus status);

    List<Project> findByIdInOrderByCreatedAtDesc(Collection<UUID> ids);

    @Modifying
    @Query("update Project p set p.ownerName = :name where p.ownerId = :userId")
    void refreshOwnerName(@Param("userId") UUID userId, @Param("name") String name);

    @org.springframework.data.jpa.repository.Query("select p.createdAt from Project p where p.createdAt >= :since")
    java.util.List<java.time.Instant> startedSince(@org.springframework.data.repository.query.Param("since") java.time.Instant since);

    @org.springframework.data.jpa.repository.Query("select p.completedAt from Project p where p.completedAt >= :since")
    java.util.List<java.time.Instant> finishedSince(@org.springframework.data.repository.query.Param("since") java.time.Instant since);

}

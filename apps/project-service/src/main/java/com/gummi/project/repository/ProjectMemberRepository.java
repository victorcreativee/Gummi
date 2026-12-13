package com.gummi.project.repository;

import com.gummi.project.model.MemberStatus;
import com.gummi.project.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID> {

    List<ProjectMember> findByProjectId(UUID projectId);

    List<ProjectMember> findByProjectIdAndStatus(UUID projectId, MemberStatus status);

    Optional<ProjectMember> findByProjectIdAndUserId(UUID projectId, UUID userId);

    List<ProjectMember> findByUserIdAndStatus(UUID userId, MemberStatus status);

    List<ProjectMember> findByUserId(UUID userId);

    List<ProjectMember> findByStatus(MemberStatus status);

    List<ProjectMember> findByProjectIdInAndStatus(java.util.Collection<UUID> projectIds, MemberStatus status);

    long countByProjectIdAndStatus(UUID projectId, MemberStatus status);

    @Query("select m.projectId, count(m) from ProjectMember m where m.status = :status group by m.projectId")
    List<Object[]> countByProject(@Param("status") MemberStatus status);

    /** Names come from the login token, so they're refreshed whenever someone acts. */
    @Modifying
    @Query("update ProjectMember m set m.name = :name, m.userRole = :role where m.userId = :userId")
    void refreshIdentity(@Param("userId") UUID userId, @Param("name") String name, @Param("role") String role);
}

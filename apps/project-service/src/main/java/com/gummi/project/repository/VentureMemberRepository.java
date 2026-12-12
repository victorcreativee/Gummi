package com.gummi.project.repository;

import com.gummi.project.model.VentureMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentureMemberRepository extends JpaRepository<VentureMember, UUID> {

    List<VentureMember> findByVentureId(UUID ventureId);

    List<VentureMember> findByUserIdAndStatus(UUID userId, VentureMember.Status status);

    Optional<VentureMember> findByVentureIdAndUserId(UUID ventureId, UUID userId);
}

package com.gummi.user.repository;

import com.gummi.user.model.CommunityBan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunityBanRepository extends JpaRepository<CommunityBan, UUID> {

    boolean existsByCommunityIdAndUserId(UUID communityId, UUID userId);

    Optional<CommunityBan> findByCommunityIdAndUserId(UUID communityId, UUID userId);

    List<CommunityBan> findByCommunityIdOrderByBannedAtDesc(UUID communityId);
}

package com.gummi.user.repository;

import com.gummi.user.model.CommunityMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunityMemberRepository extends JpaRepository<CommunityMember, UUID> {

    Optional<CommunityMember> findByCommunityIdAndUserId(UUID communityId, UUID userId);

    List<CommunityMember> findByCommunityIdAndStatusOrderByJoinedAtAsc(UUID communityId, CommunityMember.Status status);

    List<CommunityMember> findByUserIdAndStatus(UUID userId, CommunityMember.Status status);

    long countByCommunityIdAndStatus(UUID communityId, CommunityMember.Status status);

    long countByCommunityIdAndStatusAndJoinedAtAfter(UUID communityId, CommunityMember.Status status, java.time.Instant since);
}

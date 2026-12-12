package com.gummi.user.repository;

import com.gummi.user.model.CommunityPost;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CommunityPostRepository extends JpaRepository<CommunityPost, UUID> {

    List<CommunityPost> findByCommunityIdAndParentIdIsNullAndRemovedFalseOrderByCreatedAtDesc(UUID communityId, Pageable page);

    List<CommunityPost> findByParentIdInAndRemovedFalseOrderByCreatedAtAsc(Collection<UUID> parentIds);

    long countByCommunityIdAndParentIdIsNullAndRemovedFalse(UUID communityId);

    List<CommunityPost> findByCommunityIdAndPinnedAtNotNullAndRemovedFalseOrderByPinnedAtDesc(UUID communityId);

    long countByCommunityIdAndRemovedFalseAndCreatedAtAfter(UUID communityId, java.time.Instant since);

    @org.springframework.data.jpa.repository.Query("select count(distinct p.authorId) from CommunityPost p where p.communityId = :communityId and p.removed = false and p.createdAt > :since")
    long countPostersSince(@org.springframework.data.repository.query.Param("communityId") UUID communityId,
                           @org.springframework.data.repository.query.Param("since") java.time.Instant since);
}

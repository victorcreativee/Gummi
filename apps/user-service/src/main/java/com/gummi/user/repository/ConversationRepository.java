package com.gummi.user.repository;

import com.gummi.user.model.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    Optional<Conversation> findByUserAAndUserB(UUID userA, UUID userB);

    @Query("select c from Conversation c where (c.userA = :userId or c.userB = :userId) and c.lastMessageAt is not null order by c.lastMessageAt desc")
    List<Conversation> findForUser(@Param("userId") UUID userId);

    long countByStartedByAndCreatedAtAfter(UUID startedBy, Instant after);
}

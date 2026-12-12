package com.gummi.user.repository;

import com.gummi.user.model.DirectMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DirectMessageRepository extends JpaRepository<DirectMessage, UUID> {

    List<DirectMessage> findByConversationIdOrderByCreatedAtDesc(UUID conversationId, Pageable page);
}

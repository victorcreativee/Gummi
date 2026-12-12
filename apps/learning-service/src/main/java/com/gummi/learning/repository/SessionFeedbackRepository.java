package com.gummi.learning.repository;

import com.gummi.learning.model.SessionFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessionFeedbackRepository extends JpaRepository<SessionFeedback, UUID> {

    Optional<SessionFeedback> findBySessionIdAndUserId(UUID sessionId, UUID userId);

    List<SessionFeedback> findBySessionIdOrderByCreatedAtDesc(UUID sessionId);

    List<SessionFeedback> findByHostIdOrderByCreatedAtDesc(UUID hostId);
}

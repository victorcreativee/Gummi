package com.gummi.learning.repository;

import com.gummi.learning.model.LearningSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface LearningSessionRepository extends JpaRepository<LearningSession, UUID> {

    List<LearningSession> findByCancelledFalseAndStartsAtAfterOrderByStartsAtAsc(Instant after);

    List<LearningSession> findByHostIdOrderByStartsAtDesc(UUID hostId);

    List<LearningSession> findByIdInOrderByStartsAtDesc(Collection<UUID> ids);
}

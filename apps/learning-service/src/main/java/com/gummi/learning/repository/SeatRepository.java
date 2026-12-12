package com.gummi.learning.repository;

import com.gummi.learning.model.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SeatRepository extends JpaRepository<Seat, UUID> {

    List<Seat> findBySessionIdOrderByReservedAtAsc(UUID sessionId);

    List<Seat> findByUserId(UUID userId);

    List<Seat> findBySessionIdIn(java.util.Collection<UUID> sessionIds);

    Optional<Seat> findBySessionIdAndUserId(UUID sessionId, UUID userId);

    long countBySessionId(UUID sessionId);

    @Query("select s.sessionId, count(s) from Seat s group by s.sessionId")
    List<Object[]> countBySession();
}

package com.gummi.project.repository;

import com.gummi.project.model.VentureUpdate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface VentureUpdateRepository extends JpaRepository<VentureUpdate, UUID> {

    List<VentureUpdate> findByVentureIdOrderByPostedAtDesc(UUID ventureId, Pageable page);

    List<VentureUpdate> findByVentureIdInOrderByPostedAtDesc(Collection<UUID> ventureIds);

    boolean existsByVentureIdAndPostedAtAfter(UUID ventureId, Instant since);
}

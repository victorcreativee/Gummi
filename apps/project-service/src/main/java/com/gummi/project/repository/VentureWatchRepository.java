package com.gummi.project.repository;

import com.gummi.project.model.VentureWatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentureWatchRepository extends JpaRepository<VentureWatch, UUID> {

    Optional<VentureWatch> findByVentureIdAndUserId(UUID ventureId, UUID userId);

    List<VentureWatch> findByVentureId(UUID ventureId);

    List<VentureWatch> findByUserIdOrderBySinceDesc(UUID userId);

    long countByVentureId(UUID ventureId);

    long countByUserId(UUID userId);
}

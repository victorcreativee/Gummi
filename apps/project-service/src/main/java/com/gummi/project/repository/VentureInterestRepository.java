package com.gummi.project.repository;

import com.gummi.project.model.VentureInterest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentureInterestRepository extends JpaRepository<VentureInterest, UUID> {

    List<VentureInterest> findByVentureIdOrderBySentAtDesc(UUID ventureId);

    Optional<VentureInterest> findByVentureIdAndFromId(UUID ventureId, UUID fromId);
}

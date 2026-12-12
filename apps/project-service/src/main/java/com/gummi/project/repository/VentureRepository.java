package com.gummi.project.repository;

import com.gummi.project.model.Venture;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VentureRepository extends JpaRepository<Venture, UUID> {

    List<Venture> findAllByOrderByCreatedAtDesc();

    Optional<Venture> findByProjectId(UUID projectId);
}

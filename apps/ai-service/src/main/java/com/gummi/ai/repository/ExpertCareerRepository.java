package com.gummi.ai.repository;

import com.gummi.ai.model.ExpertCareer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ExpertCareerRepository extends JpaRepository<ExpertCareer, UUID> {

    java.util.List<ExpertCareer> findByUserId(java.util.UUID userId);

    java.util.List<ExpertCareer> findByCareerIn(java.util.Collection<com.gummi.ai.model.CareerCategory> careers);
}

package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OpportunityRepository extends JpaRepository<Opportunity, UUID> {

    List<Opportunity> findByClosedFalseOrderByCreatedAtDesc();

    List<Opportunity> findByPosterIdOrderByCreatedAtDesc(UUID posterId);
}

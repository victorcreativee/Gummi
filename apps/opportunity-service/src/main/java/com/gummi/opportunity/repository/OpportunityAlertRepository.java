package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.OpportunityAlert;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OpportunityAlertRepository extends JpaRepository<OpportunityAlert, UUID> {

    /** A loose match on the stored names; callers check the exact field with follows(). */
    List<OpportunityAlert> findByCareersContainingOrderByUpdatedAtAsc(String career, Pageable page);
}

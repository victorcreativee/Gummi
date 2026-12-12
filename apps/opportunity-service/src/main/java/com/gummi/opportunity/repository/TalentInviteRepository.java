package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.TalentInvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TalentInviteRepository extends JpaRepository<TalentInvite, UUID> {

    List<TalentInvite> findByPosterIdOrderBySentAtDesc(UUID posterId);

    List<TalentInvite> findByUserId(UUID userId);

    boolean existsByOpportunityIdAndUserId(UUID opportunityId, UUID userId);

    long countByPosterIdAndSentAtAfter(UUID posterId, Instant since);
}

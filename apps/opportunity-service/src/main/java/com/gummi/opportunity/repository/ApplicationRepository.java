package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    List<Application> findByOpportunityIdOrderByCreatedAtAsc(UUID opportunityId);

    List<Application> findByApplicantIdOrderByUpdatedAtDesc(UUID applicantId);

    List<Application> findByOpportunityIdInOrderByCreatedAtAsc(java.util.Collection<UUID> opportunityIds);

    boolean existsByOpportunityIdAndApplicantId(UUID opportunityId, UUID applicantId);

    @Query("select a.opportunityId, count(a) from Application a group by a.opportunityId")
    List<Object[]> countByOpportunity();

    @org.springframework.data.jpa.repository.Query("select a.createdAt from Application a where a.createdAt >= :since")
    java.util.List<java.time.Instant> appliedSince(@org.springframework.data.repository.query.Param("since") java.time.Instant since);

    /** When an offer was accepted; updatedAt is the last change, which for an accepted application is the acceptance. */
    @org.springframework.data.jpa.repository.Query("select a.updatedAt from Application a where a.status = com.gummi.opportunity.model.ApplicationStatus.ACCEPTED and a.updatedAt >= :since")
    java.util.List<java.time.Instant> hiredSince(@org.springframework.data.repository.query.Param("since") java.time.Instant since);


    java.util.List<com.gummi.opportunity.model.Application> findByStatusAndInterviewAtBetweenAndInterviewRemindedAtIsNull(
            com.gummi.opportunity.model.ApplicationStatus status, java.time.Instant from, java.time.Instant to);
}

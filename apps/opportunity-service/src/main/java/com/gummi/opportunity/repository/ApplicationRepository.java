package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    List<Application> findByOpportunityIdOrderByCreatedAtAsc(UUID opportunityId);

    List<Application> findByApplicantIdOrderByUpdatedAtDesc(UUID applicantId);

    boolean existsByOpportunityIdAndApplicantId(UUID opportunityId, UUID applicantId);

    @Query("select a.opportunityId, count(a) from Application a group by a.opportunityId")
    List<Object[]> countByOpportunity();
}

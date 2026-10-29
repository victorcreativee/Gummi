package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.ApplyRequest;
import com.gummi.opportunity.dto.StatusRequest;
import com.gummi.opportunity.dto.TrustSnapshot;
import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.ApplicationStatus;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static com.gummi.opportunity.model.ApplicationStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OpportunityServiceTest {

    private final UUID opportunityId = UUID.randomUUID();
    private final UUID posterId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID proofId = UUID.randomUUID();

    private ApplicationRepository applications;
    private TrustClient trust;
    private OpportunityService service;
    private Opportunity opportunity;

    @BeforeEach
    void setUp() {
        OpportunityRepository opportunities = mock(OpportunityRepository.class);
        applications = mock(ApplicationRepository.class);
        trust = mock(TrustClient.class);
        service = new OpportunityService(opportunities, applications, trust);

        opportunity = new Opportunity();
        opportunity.setPosterId(posterId);
        opportunity.setMinVerifiedProofs(1);
        opportunity.setMinCollaborationScore(4.0);
        when(opportunities.findById(opportunityId)).thenReturn(Optional.of(opportunity));
        when(applications.save(any())).thenAnswer(call -> call.getArgument(0));
        when(trust.proofIdsOf(memberId)).thenReturn(Set.of(proofId));
    }

    private ApplyRequest apply(String role, List<UUID> proofs) {
        return new ApplyRequest(memberId, "Aline", role, "I built a savings dashboard used by 40 groups.", proofs);
    }

    /** Stubs an application in the given status and returns its ID. */
    private UUID stubApplication(Application application, ApplicationStatus status) {
        application.setOpportunityId(opportunityId);
        application.setApplicantId(memberId);
        application.moveTo(status);
        UUID id = UUID.randomUUID();
        when(applications.findById(id)).thenReturn(Optional.of(application));
        return id;
    }

    @Test
    void missingTrustIsSpelledOut() {
        assertEquals(List.of("1 more verified proof", "teammate ratings from a completed project"),
                opportunity.missingFor(new TrustSnapshot(0, null, 0)));
        assertEquals(List.of("a collaboration score of 4.0 or more"),
                opportunity.missingFor(new TrustSnapshot(2, 3.6, 3)));
        assertTrue(opportunity.missingFor(new TrustSnapshot(1, 4.0, 1)).isEmpty());
    }

    @Test
    void lockedOpportunityRefusesTheApplication() {
        when(trust.trustOf(memberId)).thenReturn(new TrustSnapshot(0, 4.5, 2));
        NotAllowedException refused = assertThrows(NotAllowedException.class,
                () -> service.apply(opportunityId, apply("MEMBER", List.of())));
        assertTrue(refused.getMessage().contains("1 more verified proof"));
    }

    @Test
    void qualifiedMemberAppliesWithTheirTrustRecorded() {
        when(trust.trustOf(memberId)).thenReturn(new TrustSnapshot(2, 4.4, 3));
        Application application = service.apply(opportunityId, apply("MEMBER", List.of(proofId)));
        assertEquals(APPLIED, application.getStatus());
        assertEquals(2, application.getVerifiedProofs());
        assertEquals(4.4, application.getCollaborationScore());
        assertEquals(List.of(proofId.toString()), application.getProofIds());
    }

    @Test
    void someoneElsesProofCannotBeAttached() {
        when(trust.trustOf(memberId)).thenReturn(new TrustSnapshot(2, 4.4, 3));
        assertThrows(NotAllowedException.class,
                () -> service.apply(opportunityId, apply("MEMBER", List.of(UUID.randomUUID()))));
    }

    @Test
    void organizationsDoNotApply() {
        assertThrows(NotAllowedException.class, () -> service.apply(opportunityId, apply("ORGANIZATION", List.of())));
        verifyNoInteractions(trust);
    }

    @Test
    void offerMustComeBeforeAcceptance() {
        Application application = new Application();
        UUID id = stubApplication(application, APPLIED);
        assertThrows(NotAllowedException.class,
                () -> service.respond(id, new StatusRequest(memberId, "Aline", "MEMBER", ACCEPTED)));

        service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", OFFERED));
        service.respond(id, new StatusRequest(memberId, "Aline", "MEMBER", ACCEPTED));
        assertEquals(ACCEPTED, application.getStatus());
    }

    @Test
    void onlyThePosterDecidesAndSettledApplicationsStaySettled() {
        Application application = new Application();
        UUID id = stubApplication(application, APPLIED);
        assertThrows(NotAllowedException.class,
                () -> service.decide(id, new StatusRequest(memberId, "Aline", "MEMBER", OFFERED)));

        service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", DECLINED));
        assertThrows(NotAllowedException.class,
                () -> service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", OFFERED)));
    }
}

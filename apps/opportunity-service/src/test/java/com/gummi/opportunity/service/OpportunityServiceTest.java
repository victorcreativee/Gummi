package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.ApplyRequest;
import com.gummi.opportunity.dto.StatusRequest;
import com.gummi.opportunity.dto.TrustSnapshot;
import com.gummi.opportunity.dto.UpdateOpportunityRequest;
import com.gummi.opportunity.model.CareerCategory;
import com.gummi.opportunity.model.OpportunityType;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.contains;

class OpportunityServiceTest {

    private final UUID opportunityId = UUID.randomUUID();
    private final UUID posterId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID proofId = UUID.randomUUID();

    private ApplicationRepository applications;
    private TrustClient trust;
    private OpportunityService service;
    private Opportunity opportunity;

    private Notifier notifier;

    @BeforeEach
    void setUp() {
        OpportunityRepository opportunities = mock(OpportunityRepository.class);
        applications = mock(ApplicationRepository.class);
        trust = mock(TrustClient.class);
        notifier = mock(Notifier.class);
        service = new OpportunityService(opportunities, applications, trust, notifier, mock(OpportunityAlerts.class));

        opportunity = new Opportunity();
        opportunity.setPosterId(posterId);
        opportunity.setMinVerifiedProofs(1);
        opportunity.setCareerCategory(CareerCategory.CREATIVE_DESIGN);
        when(trust.professionalCareersOf(any())).thenReturn(java.util.List.of("CREATIVE_DESIGN"));
        opportunity.setMinCollaborationScore(4.0);
        when(opportunities.findById(opportunityId)).thenReturn(Optional.of(opportunity));
        when(applications.save(any())).thenAnswer(call -> call.getArgument(0));
        when(opportunities.save(any())).thenAnswer(call -> call.getArgument(0));
        opportunity.setType(OpportunityType.JOB);
        when(trust.proofIdsOf(memberId)).thenReturn(Set.of(proofId));
    }

    @Test
    void onlyAProfessionalInThatCareerCanApply() {
        when(trust.professionalCareersOf(memberId)).thenReturn(List.of("ANIMATION"));

        assertThrows(NotAllowedException.class, () -> service.apply(opportunityId, apply("MEMBER", List.of())));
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
                () -> service.respond(id, new StatusRequest(memberId, "Aline", "MEMBER", ACCEPTED, null)));

        service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", OFFERED, null));
        service.respond(id, new StatusRequest(memberId, "Aline", "MEMBER", ACCEPTED, null));
        assertEquals(ACCEPTED, application.getStatus());
    }

    @Test
    void onlyThePosterDecidesAndSettledApplicationsStaySettled() {
        Application application = new Application();
        UUID id = stubApplication(application, APPLIED);
        assertThrows(NotAllowedException.class,
                () -> service.decide(id, new StatusRequest(memberId, "Aline", "MEMBER", OFFERED, null)));

        service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", DECLINED, null));
        assertThrows(NotAllowedException.class,
                () -> service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", OFFERED, null)));
    }

    private UpdateOpportunityRequest edit(UUID actorId, OpportunityType type, int minProofs, Double minScore) {
        return new UpdateOpportunityRequest(actorId, "Org", "ORGANIZATION", type, "Junior designer (updated)",
                "A longer description of the work, the team and what a good first month looks like here.",
                CareerCategory.CREATIVE_DESIGN, "Kigali", "$400 / month", minProofs, minScore, null);
    }

    @Test
    void onlyThePosterEditsAnOpenOpportunity() {
        assertThrows(NotAllowedException.class,
                () -> service.updateOpportunity(opportunityId, edit(memberId, OpportunityType.JOB, 1, 4.0)));

        Opportunity updated = service.updateOpportunity(opportunityId, edit(posterId, OpportunityType.FREELANCE, 2, 4.5));
        assertEquals("Junior designer (updated)", updated.getTitle());
        assertEquals(2, updated.getMinVerifiedProofs());

        opportunity.close();
        assertThrows(NotAllowedException.class,
                () -> service.updateOpportunity(opportunityId, edit(posterId, OpportunityType.FREELANCE, 2, 4.5)));
    }

    @Test
    void applicationsFixTheTypeAndRequirements() {
        when(applications.findByOpportunityIdOrderByCreatedAtAsc(opportunityId)).thenReturn(List.of(new Application()));
        assertThrows(NotAllowedException.class,
                () -> service.updateOpportunity(opportunityId, edit(posterId, OpportunityType.JOB, 3, 4.0)));
        assertThrows(NotAllowedException.class,
                () -> service.updateOpportunity(opportunityId, edit(posterId, OpportunityType.INTERNSHIP, 1, 4.0)));
        assertEquals("Junior designer (updated)",
                service.updateOpportunity(opportunityId, edit(posterId, OpportunityType.JOB, 1, 4.0)).getTitle());
    }

    @Test
    void anOfferCarriesTheNextSteps() {
        UUID id = stubApplication(new Application(), APPLIED);
        Application offered = service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", OFFERED,
                "  Email hiring@example.test to set a start date.  "));
        assertEquals("Email hiring@example.test to set a start date.", offered.getOfferMessage());
    }

    @Test
    void offersAndAnswersReachTheOtherSide() {
        UUID id = stubApplication(new Application(), APPLIED);

        service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", OFFERED, null));
        verify(notifier).send(eq(memberId), contains("made you an offer"), any());

        service.respond(id, new StatusRequest(memberId, "Aline", "MEMBER", ACCEPTED, null));
        verify(notifier).send(eq(posterId), contains("accepted your offer"), any());
    }

    private Application named(UUID applicant, String name, ApplicationStatus status, List<UUID> proofs) {
        Application a = new Application();
        a.setOpportunityId(opportunityId);
        a.setApplicantId(applicant);
        a.setApplicantName(name);
        a.setNote("I built a savings dashboard used by 40 groups.");
        a.setProofIds(proofs);
        a.recordTrust(new TrustSnapshot(2, 4.4, 3));
        a.moveTo(status);
        return a;
    }

    @Test
    void thePosterReadsApplicationsWithoutNamesUntilTheyShortlist() {
        UUID other = UUID.randomUUID();
        Application first = named(memberId, "Aline", APPLIED, List.of(proofId));
        Application second = named(other, "Brian", SHORTLISTED, List.of());
        when(applications.findByOpportunityIdOrderByCreatedAtAsc(opportunityId)).thenReturn(List.of(first, second));
        when(trust.proofsOf(any())).thenReturn(List.of(
                new TrustClient.ProofLine(proofId, memberId, "Aline", "Savings dashboard", "CREATIVE_DESIGN", "Figma", true)));

        var seen = service.getApplications(opportunityId, new Actor(posterId, "Org", "ORGANIZATION"));
        assertEquals("Applicant 1", seen.get(0).label());
        assertNull(seen.get(0).applicantName());
        assertNull(seen.get(0).applicantId());
        assertEquals("Savings dashboard", seen.get(0).proofs().get(0).title());
        assertNull(seen.get(0).proofs().get(0).id(), "A proof page would name its owner");
        assertEquals("Brian", seen.get(1).applicantName());
        assertThrows(NotAllowedException.class,
                () -> service.getApplications(opportunityId, new Actor(memberId, "Aline", "MEMBER")));
    }

    @Test
    void theApplyNoticeNamesNobody() {
        when(trust.trustOf(memberId)).thenReturn(new TrustSnapshot(2, 4.4, 3));
        service.apply(opportunityId, apply("MEMBER", List.of()));
        verify(notifier).send(eq(posterId), argThat(m -> m.startsWith("Someone new applied") && !m.contains("Aline")), any());
    }

    @Test
    void aDeclineCanCarryANoteAndClosingAnswersEveryoneStillWaiting() {
        UUID id = stubApplication(new Application(), APPLIED);
        service.decide(id, new StatusRequest(posterId, "Org", "ORGANIZATION", DECLINED, "We needed more motion work."));
        assertEquals("We needed more motion work.", applications.findById(id).orElseThrow().getDeclineNote());

        Application waiting = named(UUID.randomUUID(), "Kalisa", APPLIED, List.of());
        Application shortlisted = named(UUID.randomUUID(), "Ines", SHORTLISTED, List.of());
        Application offered = named(UUID.randomUUID(), "Brian", OFFERED, List.of());
        when(applications.findByOpportunityIdOrderByCreatedAtAsc(opportunityId)).thenReturn(List.of(waiting, shortlisted, offered));
        service.close(opportunityId, new Actor(posterId, "Org", "ORGANIZATION"), "We hired someone. Thank you for applying.");
        assertEquals(DECLINED, waiting.getStatus());
        assertEquals(DECLINED, shortlisted.getStatus());
        assertEquals(OFFERED, offered.getStatus(), "An open offer stays for the applicant to answer");
        assertEquals("We hired someone. Thank you for applying.", waiting.getDeclineNote());
        assertFalse(waiting.isRevealed(), "Never shortlisted, so still nameless");
        assertTrue(shortlisted.isRevealed(), "A name the poster has seen stays shown after a decline");
        verify(notifier).send(eq(waiting.getApplicantId()), contains("has closed"), any());
    }
}

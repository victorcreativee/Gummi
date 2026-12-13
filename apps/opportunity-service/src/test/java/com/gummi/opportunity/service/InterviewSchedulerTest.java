package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.InterviewRequests;
import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.ApplicationStatus;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InterviewSchedulerTest {

    private final Instant now = Instant.parse("2026-12-13T09:00:00Z");
    private final UUID posterId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID applicationId = UUID.randomUUID();
    private final Instant tuesday10 = Instant.parse("2026-12-15T08:00:00Z"); // 10:00 in Kigali
    private final Instant wednesday14 = Instant.parse("2026-12-16T12:00:00Z");

    private ApplicationRepository applications;
    private Notifier notifier;
    private InterviewScheduler scheduler;
    private Application application;

    @BeforeEach
    void setUp() {
        applications = mock(ApplicationRepository.class);
        OpportunityRepository opportunities = mock(OpportunityRepository.class);
        notifier = mock(Notifier.class);
        scheduler = new InterviewScheduler(applications, opportunities, notifier, Clock.fixed(now, ZoneOffset.UTC));

        Opportunity opportunity = new Opportunity();
        opportunity.setPosterId(posterId);
        opportunity.setPosterName("Kigali Studio");
        opportunity.setTitle("Motion designer");
        UUID opportunityId = UUID.randomUUID();
        application = new Application();
        application.setOpportunityId(opportunityId);
        application.setApplicantId(memberId);
        application.setApplicantName("Ines");
        application.moveTo(ApplicationStatus.SHORTLISTED);
        when(applications.findById(applicationId)).thenReturn(Optional.of(application));
        when(opportunities.findById(opportunityId)).thenReturn(Optional.of(opportunity));
        when(applications.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private InterviewRequests.Propose propose(UUID by, List<Instant> times) {
        return new InterviewRequests.Propose(by, "Kigali Studio", "ORGANIZATION", times, " Kigali Studio, KN 4 Ave ");
    }

    private InterviewRequests.Reply reply(UUID by, Instant time) {
        return new InterviewRequests.Reply(by, "Ines", "MEMBER", time, null);
    }

    @Test
    void posterOffersTimesAndTheApplicantPicksOne() {
        scheduler.propose(applicationId, propose(posterId, List.of(wednesday14, tuesday10)));
        assertEquals(List.of(tuesday10, wednesday14), application.getInterviewOptions(), "sorted");
        assertEquals("Kigali Studio, KN 4 Ave", application.getInterviewWhere());
        verify(notifier).send(eq(memberId), contains("would like to interview you"), anyString());

        scheduler.reply(applicationId, reply(memberId, tuesday10));
        assertEquals(tuesday10, application.getInterviewAt());
        assertTrue(application.getInterviewOptions().isEmpty());
        verify(notifier).send(eq(posterId), contains("Tue 15 Dec, 10:00 Kigali time"), anyString());
    }

    @Test
    void onlyThePosterOffersAndOnlyToSomeoneShortlisted() {
        assertThrows(NotAllowedException.class, () -> scheduler.propose(applicationId, propose(memberId, List.of(tuesday10))));
        application.moveTo(ApplicationStatus.APPLIED);
        assertThrows(NotAllowedException.class, () -> scheduler.propose(applicationId, propose(posterId, List.of(tuesday10))));
    }

    @Test
    void timesMustBeAheadDistinctAndWithinSixtyDays() {
        assertThrows(BadRequestException.class, () -> scheduler.propose(applicationId, propose(posterId, List.of(now.plusSeconds(1800)))));
        assertThrows(BadRequestException.class, () -> scheduler.propose(applicationId, propose(posterId, List.of(now.plusSeconds(61L * 86400)))));
        assertThrows(BadRequestException.class, () -> scheduler.propose(applicationId, propose(posterId, List.of(tuesday10, tuesday10.plusSeconds(20)))));
    }

    @Test
    void theApplicantCanOnlyPickAnOfferedTimeOrAskForOthers() {
        scheduler.propose(applicationId, propose(posterId, List.of(tuesday10)));
        assertThrows(NotAllowedException.class, () -> scheduler.reply(applicationId, reply(posterId, tuesday10)), "not theirs");
        assertThrows(BadRequestException.class, () -> scheduler.reply(applicationId, reply(memberId, wednesday14)));

        scheduler.reply(applicationId, new InterviewRequests.Reply(memberId, "Ines", "MEMBER", null, "I'm in class until 16:00"));
        assertEquals("I'm in class until 16:00", application.getInterviewAskedOther());
        assertTrue(application.getInterviewOptions().isEmpty());
        verify(notifier).send(eq(posterId), contains("asked for others"), anyString());
        assertThrows(NotAllowedException.class, () -> scheduler.reply(applicationId, reply(memberId, tuesday10)), "nothing to answer now");

        scheduler.propose(applicationId, propose(posterId, List.of(wednesday14)));
        assertNull(application.getInterviewAskedOther(), "new times clear the request");
        verify(notifier).send(eq(memberId), contains("offered new interview times"), anyString());
    }

    @Test
    void bothSidesAreRemindedOnceTheDayBefore() {
        scheduler.propose(applicationId, propose(posterId, List.of(tuesday10)));
        scheduler.reply(applicationId, reply(memberId, tuesday10));
        when(applications.findByStatusAndInterviewAtBetweenAndInterviewRemindedAtIsNull(any(), any(), any()))
                .thenReturn(List.of(application));

        assertEquals(1, scheduler.remind());
        verify(notifier).send(eq(memberId), contains("Reminder: your interview"), anyString());
        verify(notifier).send(eq(posterId), contains("Reminder: you're interviewing Ines"), anyString());
    }
}

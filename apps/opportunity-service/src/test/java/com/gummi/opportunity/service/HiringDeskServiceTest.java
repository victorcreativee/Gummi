package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.DeskRequests;
import com.gummi.opportunity.dto.HiringDesk;
import com.gummi.opportunity.model.*;
import com.gummi.opportunity.repository.ApplicantNoteRepository;
import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import com.gummi.opportunity.repository.TalentInviteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class HiringDeskServiceTest {

    private final Instant now = Instant.parse("2026-12-12T10:00:00Z");
    private final UUID poster = UUID.randomUUID();
    private final Actor org = new Actor(poster, "Studio", "ORGANIZATION");

    private OpportunityRepository opportunities;
    private ApplicationRepository applications;
    private TalentInviteRepository invites;
    private ApplicantNoteRepository notes;
    private HiringDeskService desk;
    private final Map<UUID, ApplicantNote> noteStore = new HashMap<>();
    private Opportunity role;
    private final List<Application> apps = new ArrayList<>();

    @BeforeEach
    void setUp() {
        opportunities = mock(OpportunityRepository.class);
        applications = mock(ApplicationRepository.class);
        invites = mock(TalentInviteRepository.class);
        notes = mock(ApplicantNoteRepository.class);
        desk = new HiringDeskService(opportunities, applications, invites, notes, Clock.fixed(now, ZoneOffset.UTC));

        role = new Opportunity();
        ReflectionTestUtils.setField(role, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(role, "posterId", poster);
        ReflectionTestUtils.setField(role, "title", "Motion designer");
        ReflectionTestUtils.setField(role, "createdAt", now.minus(Duration.ofDays(30)));
        when(opportunities.findByPosterIdOrderByCreatedAtDesc(poster)).thenAnswer(c -> List.of(role));
        when(opportunities.findById(role.getId())).thenReturn(Optional.of(role));
        when(applications.findByOpportunityIdInOrderByCreatedAtAsc(any())).thenAnswer(c -> apps);
        when(applications.findByOpportunityIdOrderByCreatedAtAsc(role.getId())).thenAnswer(c -> apps);
        when(applications.findById(any())).thenAnswer(c -> apps.stream().filter(a -> a.getId().equals(c.getArgument(0))).findFirst());
        when(invites.findByPosterIdOrderBySentAtDesc(poster)).thenReturn(List.of());
        when(notes.findById(any())).thenAnswer(c -> Optional.ofNullable(noteStore.get(c.<UUID>getArgument(0))));
        when(notes.save(any())).thenAnswer(c -> { ApplicantNote n = c.getArgument(0); noteStore.put(n.getApplicationId(), n); return n; });
        doAnswer(c -> noteStore.remove(((ApplicantNote) c.getArgument(0)).getApplicationId())).when(notes).delete(any());
        when(notes.findByApplicationIdIn(any())).thenAnswer(c -> List.copyOf(noteStore.values()));
    }

    private Application app(ApplicationStatus status, int daysSinceChange) {
        Application a = new Application();
        ReflectionTestUtils.setField(a, "id", UUID.randomUUID());
        a.setOpportunityId(role.getId());
        a.setApplicantId(UUID.randomUUID());
        a.setApplicantName("Hidden Person");
        ReflectionTestUtils.setField(a, "status", status);
        ReflectionTestUtils.setField(a, "updatedAt", now.minus(Duration.ofDays(daysSinceChange)));
        apps.add(a);
        return a;
    }

    @Test
    void membersDontHaveADesk() {
        assertThrows(NotAllowedException.class, () -> desk.desk(new Actor(UUID.randomUUID(), "M", "MEMBER")));
    }

    @Test
    void countsStagesAndFlagsOnlyThoseWhoWaitedTooLong() {
        app(ApplicationStatus.APPLIED, 6);       // NEW
        app(ApplicationStatus.APPLIED, 2);       // fine
        app(ApplicationStatus.OFFERED, 8);       // OFFER
        app(ApplicationStatus.SHORTLISTED, 3);   // fine
        app(ApplicationStatus.ACCEPTED, 10);     // a hire
        app(ApplicationStatus.DECLINED, 40);     // settled

        HiringDesk result = desk.desk(org);
        HiringDesk.Role r = result.roles().get(0);
        assertEquals(2, r.stages().get(ApplicationStatus.APPLIED));
        assertEquals(1, r.stages().get(ApplicationStatus.ACCEPTED));
        assertEquals(new HiringDesk.Totals(1, 4, 1, 1), result.totals());
        assertEquals(List.of("OFFER", "NEW"), result.attention().stream().map(HiringDesk.Attention::reason).toList());
    }

    @Test
    void interviewsAreListedSoonestFirstAndChangeWhatCountsAsStalled() {
        Application later = app(ApplicationStatus.SHORTLISTED, 10);
        ReflectionTestUtils.setField(later, "interviewAt", now.plus(Duration.ofDays(3)));
        ReflectionTestUtils.setField(later, "interviewWhere", "Studio");
        Application sooner = app(ApplicationStatus.SHORTLISTED, 10);
        ReflectionTestUtils.setField(sooner, "interviewAt", now.plus(Duration.ofHours(5)));
        Application waiting = app(ApplicationStatus.SHORTLISTED, 10);
        ReflectionTestUtils.setField(waiting, "interviewOptions", now.plus(Duration.ofDays(1)).toString());
        Application asked = app(ApplicationStatus.SHORTLISTED, 1);
        ReflectionTestUtils.setField(asked, "interviewAskedOther", "After 16:00");
        Application past = app(ApplicationStatus.SHORTLISTED, 10);
        ReflectionTestUtils.setField(past, "interviewAt", now.minus(Duration.ofDays(6)));
        Application justInterviewed = app(ApplicationStatus.SHORTLISTED, 10);
        ReflectionTestUtils.setField(justInterviewed, "interviewAt", now.minus(Duration.ofDays(2)));

        HiringDesk result = desk.desk(org);
        assertEquals(List.of("BOOKED", "BOOKED", "ASKED", "WAITING"), result.interviews().stream().map(HiringDesk.Interview::state).toList());
        assertEquals(sooner.getId(), result.interviews().get(0).applicationId());
        assertEquals("After 16:00", result.interviews().get(2).note());
        // Booked and waiting aren't stalled; asking for times needs the poster; 5+ days after an interview with no decision is.
        assertEquals(List.of("INTERVIEWED", "TIMES"), result.attention().stream().map(HiringDesk.Attention::reason).toList());
        assertEquals(6, result.attention().get(0).days(), "counted from the interview");
    }

    @Test
    void attentionKeepsApplicantsAnonymousUntilShortlisted() {
        app(ApplicationStatus.APPLIED, 9);
        HiringDesk.Attention a = desk.desk(org).attention().get(0);
        assertEquals("Applicant 1", a.label());
    }

    @Test
    void onlyThePosterWritesAndReadsNotes() {
        Application a = app(ApplicationStatus.APPLIED, 1);
        Actor stranger = new Actor(UUID.randomUUID(), "X", "ORGANIZATION");
        assertThrows(NotAllowedException.class, () -> desk.saveNote(a.getId(), new DeskRequests.Note(stranger.id(), "X", "ORGANIZATION", 5, "hi")));
        assertThrows(NotAllowedException.class, () -> desk.notesFor(role.getId(), stranger));

        desk.saveNote(a.getId(), new DeskRequests.Note(poster, "Studio", "ORGANIZATION", 4, "  Strong timing in the reel.  "));
        ApplicantNote saved = desk.notesFor(role.getId(), org).get(a.getId());
        assertEquals(4, saved.getRating());
        assertEquals("Strong timing in the reel.", saved.getNote());
    }

    @Test
    void clearingRatingAndNoteRemovesIt() {
        Application a = app(ApplicationStatus.APPLIED, 1);
        desk.saveNote(a.getId(), new DeskRequests.Note(poster, "S", "ORGANIZATION", 3, null));
        desk.saveNote(a.getId(), new DeskRequests.Note(poster, "S", "ORGANIZATION", null, "  "));
        assertTrue(noteStore.isEmpty());
    }

    @Test
    void ratingsShowOnTheAttentionList() {
        Application a = app(ApplicationStatus.APPLIED, 7);
        desk.saveNote(a.getId(), new DeskRequests.Note(poster, "S", "ORGANIZATION", 5, null));
        assertEquals(5, desk.desk(org).attention().get(0).rating());
    }
}

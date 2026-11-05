package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.CreateSessionRequest;
import com.gummi.learning.dto.UpdateSessionRequest;
import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.SessionFormat;
import com.gummi.learning.model.LearningSession;
import com.gummi.learning.model.Seat;
import com.gummi.learning.repository.LearningSessionRepository;
import com.gummi.learning.repository.SeatRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.contains;

class LearningServiceTest {

    private final UUID sessionId = UUID.randomUUID();
    private final UUID hostId = UUID.randomUUID();
    private final Actor member = new Actor(UUID.randomUUID(), "Aline", "MEMBER");

    private SeatRepository seats;
    private LearningService service;
    private LearningSession session;

    private Notifier notifier;
    private ProfessionalClient professionals;

    @BeforeEach
    void setUp() {
        LearningSessionRepository sessions = mock(LearningSessionRepository.class);
        seats = mock(SeatRepository.class);
        notifier = mock(Notifier.class);
        professionals = mock(ProfessionalClient.class);
        service = new LearningService(sessions, seats, mock(ChallengeClient.class), notifier, professionals);

        session = new LearningSession();
        session.setHostId(hostId);
        session.setPriceUsd(5);
        session.setCapacity(2);
        session.setDurationMinutes(60);
        session.setStartsAt(Instant.now().plusSeconds(3600));
        when(sessions.findById(sessionId)).thenReturn(Optional.of(session));
        when(seats.findBySessionIdAndUserId(any(), any())).thenReturn(Optional.empty());
        when(seats.save(any())).thenAnswer(call -> call.getArgument(0));
        when(sessions.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private CreateSessionRequest host(Actor actor) {
        return new CreateSessionRequest(actor.id(), actor.displayName(), actor.role(), "Motion basics",
                "A longer summary of what people will learn in this session.", SessionFormat.WORKSHOP,
                CareerCategory.MOTION_DESIGN, Instant.now().plusSeconds(7200), 60, 10, 3,
                "https://meet.example.test/new", null);
    }

    @Test
    void aMemberTeachesOnlyTheCareerTheyPassedIn() {
        when(professionals.careersOf(member.id())).thenReturn(List.of("ANIMATION"));
        assertThrows(NotAllowedException.class, () -> service.createSession(host(member)));

        when(professionals.careersOf(member.id())).thenReturn(List.of("MOTION_DESIGN"));
        assertEquals(member.id(), service.createSession(host(member)).getHostId());
    }

    @Test
    void organizationsDontTeach() {
        Actor organization = new Actor(UUID.randomUUID(), "Studio", "ORGANIZATION");
        assertThrows(NotAllowedException.class, () -> service.createSession(host(organization)));
    }

    private UpdateSessionRequest edit(UUID actorId, int capacity, int price) {
        return new UpdateSessionRequest(actorId, "Host", "EXPERT", "New title",
                "A longer summary of what people will learn in this session.", SessionFormat.WORKSHOP,
                CareerCategory.SOFTWARE_ENGINEERING, Instant.now().plusSeconds(7200), 90, capacity, price,
                "https://meet.example.test/new", null);
    }

    @Test
    void platformKeepsTwelvePercent() {
        assertEquals(60, FeePolicy.platformFeeCents(5));
        assertEquals(440, FeePolicy.hostEarningsCents(5));
        assertEquals(12, FeePolicy.platformFeeCents(1));
        assertEquals(0, FeePolicy.platformFeeCents(0));
        assertEquals(1000, FeePolicy.platformFeeCents(10) + FeePolicy.hostEarningsCents(10));
    }

    @Test
    void seatRecordsThePriceAndSplit() {
        Seat seat = service.reserveSeat(sessionId, member);
        assertEquals(5, seat.getPriceUsd());
        assertEquals(60, seat.getPlatformFeeCents());
        assertEquals(440, seat.getHostEarningsCents());
        assertFalse(seat.isPaid());
    }

    @Test
    void hostOrganizationsAndPartnersCannotTakeSeats() {
        assertThrows(NotAllowedException.class, () -> service.reserveSeat(sessionId, new Actor(hostId, "Host", "EXPERT")));
        assertThrows(NotAllowedException.class, () -> service.reserveSeat(sessionId, new Actor(UUID.randomUUID(), "Org", "ORGANIZATION")));
        assertThrows(NotAllowedException.class, () -> service.reserveSeat(sessionId, new Actor(UUID.randomUUID(), "P", "PARTNER")));
    }

    @Test
    void fullStartedOrCancelledSessionsTakeNoSeats() {
        when(seats.countBySessionId(sessionId)).thenReturn(2L);
        assertThrows(NotAllowedException.class, () -> service.reserveSeat(sessionId, member));

        when(seats.countBySessionId(sessionId)).thenReturn(0L);
        session.setStartsAt(Instant.now().minusSeconds(60));
        assertThrows(NotAllowedException.class, () -> service.reserveSeat(sessionId, member));

        session.setStartsAt(Instant.now().plusSeconds(3600));
        session.cancel();
        assertThrows(NotAllowedException.class, () -> service.reserveSeat(sessionId, member));
    }

    @Test
    void meetingLinkIsForTheHostAndSeatHoldersOnly() {
        session.setMeetingLink("https://meet.example/abc");
        assertThrows(NotAllowedException.class, () -> service.getAccess(sessionId, member));
        assertEquals("https://meet.example/abc", service.getAccess(sessionId, new Actor(hostId, "Host", "EXPERT")).meetingLink());

        when(seats.findBySessionIdAndUserId(sessionId, member.id())).thenReturn(Optional.of(mock(Seat.class)));
        assertEquals("https://meet.example/abc", service.getAccess(sessionId, member).meetingLink());
    }

    @Test
    void onlyTheHostCancels() {
        assertThrows(NotAllowedException.class, () -> service.cancelSession(sessionId, member));
    }

    @Test
    void onlyTheHostEditsBeforeTheStart() {
        assertThrows(NotAllowedException.class, () -> service.updateSession(sessionId, edit(member.id(), 2, 5)));

        LearningSession updated = service.updateSession(sessionId, edit(hostId, 4, 5));
        assertEquals("New title", updated.getTitle());
        assertEquals(4, updated.getCapacity());

        session.cancel();
        assertThrows(NotAllowedException.class, () -> service.updateSession(sessionId, edit(hostId, 4, 5)));
    }

    @Test
    void reservedSeatsLockThePriceAndSetAMinimumCapacity() {
        when(seats.countBySessionId(sessionId)).thenReturn(2L);
        assertThrows(NotAllowedException.class, () -> service.updateSession(sessionId, edit(hostId, 1, 5)));
        assertThrows(NotAllowedException.class, () -> service.updateSession(sessionId, edit(hostId, 3, 8)));
        assertEquals(3, service.updateSession(sessionId, edit(hostId, 3, 5)).getCapacity());
    }

    @Test
    void cancellingTellsEveryoneWithASeat() {
        Seat seat = new Seat(sessionId, member.id(), "Aline", 5, 60, 440);
        when(seats.findBySessionIdOrderByReservedAtAsc(any())).thenReturn(List.of(seat));

        service.cancelSession(sessionId, new Actor(hostId, "Host", "EXPERT"));

        verify(notifier).send(eq(member.id()), contains("cancelled"), any());
    }

    @Test
    void onlyANewTimeOrLinkTellsSeatHolders() {
        Seat seat = new Seat(sessionId, member.id(), "Aline", 5, 60, 440);
        when(seats.findBySessionIdOrderByReservedAtAsc(any())).thenReturn(List.of(seat));
        UpdateSessionRequest sameTimeAndLink = new UpdateSessionRequest(hostId, "Host", "EXPERT", "Renamed",
                "A longer summary of what people will learn in this session.", SessionFormat.WORKSHOP,
                CareerCategory.SOFTWARE_ENGINEERING, session.getStartsAt(), 60, 4, 5, "https://meet.example.test/same", null);
        session.setMeetingLink("https://meet.example.test/same");

        service.updateSession(sessionId, sameTimeAndLink);
        verify(notifier, never()).send(eq(member.id()), any(), any());

        service.updateSession(sessionId, edit(hostId, 4, 5));
        verify(notifier).send(eq(member.id()), contains("new time"), any());
    }
}

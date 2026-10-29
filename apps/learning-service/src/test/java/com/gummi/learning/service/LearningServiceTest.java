package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.model.LearningSession;
import com.gummi.learning.model.Seat;
import com.gummi.learning.repository.LearningSessionRepository;
import com.gummi.learning.repository.SeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LearningServiceTest {

    private final UUID sessionId = UUID.randomUUID();
    private final UUID hostId = UUID.randomUUID();
    private final Actor member = new Actor(UUID.randomUUID(), "Aline", "MEMBER");

    private SeatRepository seats;
    private LearningService service;
    private LearningSession session;

    @BeforeEach
    void setUp() {
        LearningSessionRepository sessions = mock(LearningSessionRepository.class);
        seats = mock(SeatRepository.class);
        service = new LearningService(sessions, seats, mock(ChallengeClient.class));

        session = new LearningSession();
        session.setHostId(hostId);
        session.setPriceUsd(5);
        session.setCapacity(2);
        session.setDurationMinutes(60);
        session.setStartsAt(Instant.now().plusSeconds(3600));
        when(sessions.findById(sessionId)).thenReturn(Optional.of(session));
        when(seats.findBySessionIdAndUserId(any(), any())).thenReturn(Optional.empty());
        when(seats.save(any())).thenAnswer(call -> call.getArgument(0));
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
}

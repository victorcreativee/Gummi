package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.TeachingRequests;
import com.gummi.learning.model.LearningSession;
import com.gummi.learning.model.Seat;
import com.gummi.learning.model.SessionFeedback;
import com.gummi.learning.model.SessionNote;
import com.gummi.learning.repository.LearningSessionRepository;
import com.gummi.learning.repository.SeatRepository;
import com.gummi.learning.repository.SessionFeedbackRepository;
import com.gummi.learning.repository.SessionNoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TeachingServiceTest {

    private final UUID host = UUID.randomUUID();
    private final UUID attendee = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();

    private LearningSessionRepository sessions;
    private SeatRepository seats;
    private SessionFeedbackRepository feedback;
    private SessionNoteRepository notes;
    private Notifier notifier;
    private TeachingService service;
    private LearningSession session;
    private final List<SessionFeedback> stored = new ArrayList<>();
    private final Map<UUID, SessionNote> noteStore = new HashMap<>();

    @BeforeEach
    void setUp() {
        sessions = mock(LearningSessionRepository.class);
        seats = mock(SeatRepository.class);
        feedback = mock(SessionFeedbackRepository.class);
        notes = mock(SessionNoteRepository.class);
        notifier = mock(Notifier.class);
        service = new TeachingService(sessions, seats, feedback, notes, notifier);

        session = new LearningSession();
        ReflectionTestUtils.setField(session, "id", UUID.randomUUID());
        session.setHostId(host);
        session.setTitle("Timing for animators");
        session.setDurationMinutes(60);
        endedAgo(Duration.ofDays(1));
        when(sessions.findById(session.getId())).thenReturn(Optional.of(session));
        when(sessions.findByHostIdOrderByStartsAtDesc(host)).thenReturn(List.of(session));

        Seat seat = new Seat(session.getId(), attendee, "Ines Uwase", 0, "USD", 0, 0);
        when(seats.findBySessionIdAndUserId(session.getId(), attendee)).thenReturn(Optional.of(seat));
        when(seats.findBySessionIdAndUserId(eq(session.getId()), argThat(id -> !attendee.equals(id)))).thenReturn(Optional.empty());
        when(seats.findBySessionIdOrderByReservedAtAsc(session.getId())).thenReturn(List.of(seat));
        when(seats.findBySessionIdIn(any())).thenReturn(List.of(seat));

        when(feedback.save(any())).thenAnswer(c -> {
            SessionFeedback f = c.getArgument(0);
            if (!stored.contains(f)) stored.add(f);
            return f;
        });
        when(feedback.findBySessionIdAndUserId(any(), any())).thenAnswer(c -> stored.stream()
                .filter(f -> f.getSessionId().equals(c.getArgument(0)) && f.getUserId().equals(c.getArgument(1))).findFirst());
        when(feedback.findBySessionIdOrderByCreatedAtDesc(any())).thenAnswer(c -> stored);
        when(feedback.findByHostIdOrderByCreatedAtDesc(any())).thenAnswer(c -> stored);
        when(notes.save(any())).thenAnswer(c -> {
            SessionNote n = c.getArgument(0);
            noteStore.put(n.getSessionId(), n);
            return n;
        });
        when(notes.findById(any())).thenAnswer(c -> Optional.ofNullable(noteStore.get((UUID) c.getArgument(0))));
    }

    private void endedAgo(Duration ago) {
        session.setStartsAt(Instant.now().minus(ago).minus(Duration.ofMinutes(60)));
    }

    private TeachingRequests.Feedback rating(UUID who, int stars, String comment, boolean shared) {
        return new TeachingRequests.Feedback(who, "Ines Uwase", "MEMBER", stars, comment, shared);
    }

    @Test
    void onlySeatHoldersRateAndOnlyAfterItEnds() {
        assertThrows(NotAllowedException.class, () -> service.rate(session.getId(), rating(stranger, 5, null, false)));
        session.setStartsAt(Instant.now().plus(Duration.ofDays(1)));
        assertThrows(NotAllowedException.class, () -> service.rate(session.getId(), rating(attendee, 5, null, false)));
        endedAgo(Duration.ofDays(31));
        var error = assertThrows(NotAllowedException.class, () -> service.rate(session.getId(), rating(attendee, 5, null, false)));
        assertTrue(error.getMessage().contains("30 days"));
    }

    @Test
    void ratingAgainUpdatesItAndTheHostIsToldOnce() {
        service.rate(session.getId(), rating(attendee, 3, null, false));
        var after = service.rate(session.getId(), rating(attendee, 5, "The timing charts finally clicked.", true));
        assertEquals(1, stored.size());
        assertEquals(5, after.mine().rating());
        verify(notifier, times(1)).send(eq(host), contains("rated it"), any());
    }

    @Test
    void theHostSeesRatingsWithoutNames() {
        service.rate(session.getId(), rating(attendee, 4, "Useful", false));
        var view = service.after(session.getId(), new Actor(host, "Esther", "EXPERT"));
        assertTrue(view.host());
        assertEquals(4.0, view.average());
        assertEquals("Useful", view.feedback().get(0).comment());
        assertNull(view.mine());
        assertThrows(NotAllowedException.class, () -> service.after(session.getId(), new Actor(stranger, "X", "MEMBER")));
    }

    @Test
    void onlySharedCommentsArePublicWithAFirstName() {
        service.rate(session.getId(), rating(attendee, 5, "The timing charts finally clicked.", true));
        var record = service.record(host);
        assertEquals(1, record.sessionsTaught());
        assertEquals(1, record.peopleTaught());
        assertEquals(1, record.comments().size());
        assertEquals("Ines", record.comments().get(0).firstName());

        service.rate(session.getId(), rating(attendee, 5, "Private now", false));
        assertTrue(service.record(host).comments().isEmpty());
        assertEquals(1, service.record(host).ratingCount());
    }

    @Test
    void sharingWithoutACommentSharesNothing() {
        service.rate(session.getId(), rating(attendee, 5, "  ", true));
        assertFalse(stored.get(0).isShared());
    }

    @Test
    void theFollowUpReachesEveryoneOnceAndCanBeEdited() {
        var attendeeTry = new TeachingRequests.FollowUp(attendee, "Ines", "MEMBER", "Here are my notes");
        assertThrows(NotAllowedException.class, () -> service.followUp(session.getId(), attendeeTry));

        service.followUp(session.getId(), new TeachingRequests.FollowUp(host, "Esther", "EXPERT", "Slides: link. Try the bouncing ball."));
        service.followUp(session.getId(), new TeachingRequests.FollowUp(host, "Esther", "EXPERT", "Slides: link. Homework: bouncing ball."));
        verify(notifier, times(1)).send(eq(attendee), contains("follow-up"), any());
        assertEquals("Slides: link. Homework: bouncing ball.", service.after(session.getId(), new Actor(attendee, "Ines", "MEMBER")).note().body());
    }

    @Test
    void noFollowUpBeforeItStartsOrOnCancelledSessions() {
        session.setStartsAt(Instant.now().plus(Duration.ofHours(2)));
        var note = new TeachingRequests.FollowUp(host, "Esther", "EXPERT", "Early notes");
        assertThrows(NotAllowedException.class, () -> service.followUp(session.getId(), note));
        endedAgo(Duration.ofDays(1));
        session.cancel();
        assertThrows(NotAllowedException.class, () -> service.followUp(session.getId(), note));
        assertEquals(0, service.record(host).sessionsTaught());
    }
}

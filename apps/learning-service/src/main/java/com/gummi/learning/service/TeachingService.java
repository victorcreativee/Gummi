package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.AfterSession;
import com.gummi.learning.dto.TeachingRecord;
import com.gummi.learning.dto.TeachingRequests;
import com.gummi.learning.model.LearningSession;
import com.gummi.learning.model.Seat;
import com.gummi.learning.model.SessionFeedback;
import com.gummi.learning.model.SessionNote;
import com.gummi.learning.repository.LearningSessionRepository;
import com.gummi.learning.repository.SeatRepository;
import com.gummi.learning.repository.SessionFeedbackRepository;
import com.gummi.learning.repository.SessionNoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** After a session: attendees rate it, the host follows up, and the host's teaching record. */
@Service
public class TeachingService {

    static final Duration RATING_WINDOW = Duration.ofDays(30);
    static final Duration FOLLOW_UP_WINDOW = Duration.ofDays(60);

    private final LearningSessionRepository sessions;
    private final SeatRepository seats;
    private final SessionFeedbackRepository feedback;
    private final SessionNoteRepository notes;
    private final Notifier notifier;

    public TeachingService(LearningSessionRepository sessions, SeatRepository seats, SessionFeedbackRepository feedback,
                           SessionNoteRepository notes, Notifier notifier) {
        this.sessions = sessions;
        this.seats = seats;
        this.feedback = feedback;
        this.notes = notes;
        this.notifier = notifier;
    }

    public AfterSession after(UUID sessionId, Actor actor) {
        LearningSession session = session(sessionId);
        boolean host = session.getHostId().equals(actor.id());
        boolean attendee = seats.findBySessionIdAndUserId(sessionId, actor.id()).isPresent();
        if (!host && !attendee) throw new NotAllowedException("This is for the host and the people who had seats.");

        AfterSession.Note note = notes.findById(sessionId)
                .map(n -> new AfterSession.Note(n.getBody(), n.getSentAt(), n.getEditedAt())).orElse(null);
        if (host) {
            List<SessionFeedback> all = feedback.findBySessionIdOrderByCreatedAtDesc(sessionId);
            return new AfterSession(true, session.isPast(), false, canFollowUp(session), note, null, average(all),
                    all.stream().map(f -> new AfterSession.Rating(f.getRating(), f.getComment(), f.getCreatedAt())).toList());
        }
        AfterSession.Mine mine = feedback.findBySessionIdAndUserId(sessionId, actor.id())
                .map(f -> new AfterSession.Mine(f.getRating(), f.getComment(), f.isShared())).orElse(null);
        return new AfterSession(false, session.isPast(), canRate(session), false, note, mine, null, List.of());
    }

    @Transactional
    public AfterSession rate(UUID sessionId, TeachingRequests.Feedback request) {
        LearningSession session = session(sessionId);
        Actor actor = request.actor();
        if (seats.findBySessionIdAndUserId(sessionId, actor.id()).isEmpty()) {
            throw new NotAllowedException("Only people who had a seat can rate a session.");
        }
        if (!session.isPast()) throw new NotAllowedException("You can rate it once the session has ended.");
        if (!canRate(session)) {
            throw new NotAllowedException(session.isCancelled()
                    ? "This session was cancelled." : "Ratings close 30 days after a session.");
        }
        Optional<SessionFeedback> existing = feedback.findBySessionIdAndUserId(sessionId, actor.id());
        SessionFeedback entry = existing.orElseGet(() -> new SessionFeedback(sessionId, session.getHostId(), actor.id()));
        String comment = request.comment() == null || request.comment().isBlank() ? null : request.comment().trim();
        entry.rate(firstName(actor.displayName()), request.rating(), comment, request.shared());
        feedback.save(entry);
        if (existing.isEmpty()) {
            notifier.send(session.getHostId(), "Someone who came to “" + session.getTitle() + "” rated it "
                    + request.rating() + " out of 5.", "/learn/" + sessionId);
        }
        return after(sessionId, actor);
    }

    @Transactional
    public AfterSession followUp(UUID sessionId, TeachingRequests.FollowUp request) {
        LearningSession session = session(sessionId);
        Actor actor = request.actor();
        if (!session.getHostId().equals(actor.id())) throw new NotAllowedException("Only the host can send a follow-up.");
        if (!canFollowUp(session)) {
            throw new NotAllowedException(session.isCancelled() ? "This session was cancelled."
                    : Instant.now().isBefore(session.getStartsAt()) ? "Send a follow-up once the session has started."
                    : "Follow-ups close 60 days after a session.");
        }
        String body = request.body().trim();
        Optional<SessionNote> existing = notes.findById(sessionId);
        if (existing.isPresent()) {
            existing.get().edit(body);
            notes.save(existing.get());
        } else {
            notes.save(new SessionNote(sessionId, body));
            seats.findBySessionIdOrderByReservedAtAsc(sessionId).forEach(seat -> notifier.send(seat.getUserId(),
                    actor.displayName() + " sent a follow-up for “" + session.getTitle() + "”.", "/learn/" + sessionId));
        }
        return after(sessionId, actor);
    }

    public TeachingRecord record(UUID hostId) {
        List<LearningSession> taught = sessions.findByHostIdOrderByStartsAtDesc(hostId).stream()
                .filter(s -> !s.isCancelled() && s.isPast()).toList();
        Map<UUID, String> titles = taught.stream().collect(Collectors.toMap(LearningSession::getId, LearningSession::getTitle));
        int people = taught.isEmpty() ? 0 : (int) seats.findBySessionIdIn(titles.keySet()).stream()
                .map(Seat::getUserId).distinct().count();
        List<SessionFeedback> all = feedback.findByHostIdOrderByCreatedAtDesc(hostId);
        List<TeachingRecord.Thanks> shared = all.stream().filter(SessionFeedback::isShared).limit(5)
                .map(f -> new TeachingRecord.Thanks(f.getFirstName(), f.getRating(), f.getComment(),
                        titles.getOrDefault(f.getSessionId(), "A session"), f.getCreatedAt())).toList();
        return new TeachingRecord(hostId, taught.size(), people, average(all), all.size(), shared);
    }

    private boolean canRate(LearningSession session) {
        return !session.isCancelled() && session.isPast()
                && Instant.now().isBefore(session.getEndsAt().plus(RATING_WINDOW));
    }

    private boolean canFollowUp(LearningSession session) {
        return !session.isCancelled() && !Instant.now().isBefore(session.getStartsAt())
                && Instant.now().isBefore(session.getEndsAt().plus(FOLLOW_UP_WINDOW));
    }

    private LearningSession session(UUID id) {
        return sessions.findById(id).orElseThrow(() -> new NotFoundException("Session not found"));
    }

    private static Double average(List<SessionFeedback> list) {
        if (list.isEmpty()) return null;
        double avg = list.stream().mapToInt(SessionFeedback::getRating).average().orElse(0);
        return Math.round(avg * 10) / 10.0;
    }

    private static String firstName(String name) {
        String first = name == null ? "" : name.trim().split("\\s+")[0];
        return first.isEmpty() ? "A member" : first.length() > 60 ? first.substring(0, 60) : first;
    }
}

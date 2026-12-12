package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.CreateSessionRequest;
import com.gummi.learning.dto.SessionAccess;
import com.gummi.learning.dto.UpdateSessionRequest;
import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.LearningSession;
import com.gummi.learning.model.Seat;
import com.gummi.learning.repository.LearningSessionRepository;
import com.gummi.learning.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LearningService {

    private static final Set<String> LEARNER_ROLES = Set.of("MEMBER", "EXPERT");
    /** How long finished sessions stay in the main list. */
    private static final Duration RECENT = Duration.ofDays(30);

    private final LearningSessionRepository sessions;
    private final SeatRepository seats;
    private final ChallengeClient challenges;
    private final Notifier notifier;
    private final ProfessionalClient professionals;
    private final PaymentClient payments;

    public LearningService(
            LearningSessionRepository sessions,
            SeatRepository seats,
            ChallengeClient challenges,
            Notifier notifier,
            ProfessionalClient professionals,
            PaymentClient payments
    ) {
        this.sessions = sessions;
        this.seats = seats;
        this.challenges = challenges;
        this.notifier = notifier;
        this.professionals = professionals;
        this.payments = payments;
    }

    /** Experts teach; Members teach the careers the evaluator has passed them in. */
    private void requireTeacher(Actor actor, CareerCategory career) {
        if (!LEARNER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Sessions are taught by Experts and Professionals.");
        }
        if ("MEMBER".equals(actor.role()) && !professionals.careersOf(actor.id()).contains(career.name())) {
            throw new NotAllowedException("You can teach once you're a Professional in this career.");
        }
    }

    public LearningSession createSession(CreateSessionRequest request) {
        Actor actor = request.actor();
        requireTeacher(actor, request.careerCategory());
        if (request.challengeId() != null && !actor.id().equals(challenges.creatorOf(request.challengeId()))) {
            throw new NotAllowedException("You can only attach a challenge you set.");
        }

        LearningSession session = new LearningSession();
        session.setTitle(request.title());
        session.setSummary(request.summary());
        session.setFormat(request.format());
        session.setCareerCategory(request.careerCategory());
        session.setStartsAt(request.startsAt());
        session.setDurationMinutes(request.durationMinutes());
        session.setCapacity(request.capacity());
        session.setCurrency(currencyOf(request.currency()));
        session.setPrice(checkedPrice(request.price(), session.getCurrency()));
        session.setMeetingLink(request.meetingLink());
        session.setChallengeId(request.challengeId());
        session.setHostId(actor.id());
        session.setHostName(actor.displayName());
        return sessions.save(session).withSeatsTaken(0);
    }

    /**
     * The host can change a session until it starts. Seats already reserved keep their price,
     * so the price can only change while nobody has a seat, and capacity can't drop below them.
     */
    @Transactional
    public LearningSession updateSession(UUID sessionId, UpdateSessionRequest request) {
        LearningSession session = getSession(sessionId);
        Actor actor = request.actor();
        if (!session.getHostId().equals(actor.id())) {
            throw new NotAllowedException("Only the host can edit this session.");
        }
        if (request.careerCategory() != session.getCareerCategory()) {
            requireTeacher(actor, request.careerCategory());
        }
        if (!session.isOpen()) {
            throw new NotAllowedException(session.isCancelled()
                    ? "A cancelled session can't be edited."
                    : "A session can't be edited once it has started.");
        }
        int taken = session.getSeatsTaken();
        if (request.capacity() < taken) {
            throw new NotAllowedException(taken + (taken == 1 ? " person has" : " people have")
                    + " a seat, so there must be at least " + taken + " seats.");
        }
        if (taken > 0 && (!request.price().equals(session.getPrice()) || !currencyOf(request.currency()).equals(session.getCurrency()))) {
            throw new NotAllowedException("People have already reserved at this price, so it can't change.");
        }
        if (request.challengeId() != null && !request.challengeId().equals(session.getChallengeId())
                && !actor.id().equals(challenges.creatorOf(request.challengeId()))) {
            throw new NotAllowedException("You can only attach a challenge you set.");
        }

        boolean newTime = !request.startsAt().equals(session.getStartsAt());
        boolean newLink = !request.meetingLink().trim().equals(session.getMeetingLink());

        session.setTitle(request.title());
        session.setSummary(request.summary());
        session.setFormat(request.format());
        session.setCareerCategory(request.careerCategory());
        session.setStartsAt(request.startsAt());
        session.setDurationMinutes(request.durationMinutes());
        session.setCapacity(request.capacity());
        session.setCurrency(currencyOf(request.currency()));
        session.setPrice(checkedPrice(request.price(), session.getCurrency()));
        session.setMeetingLink(request.meetingLink());
        session.setChallengeId(request.challengeId());

        if (newTime || newLink) {
            tellSeatHolders(session, "“" + session.getTitle() + "” has a new " + (newTime ? "time" : "meeting link") + ".");
        }
        return sessions.save(session).withSeatsTaken(taken);
    }

    /** Upcoming sessions and those that ended in the last month, soonest first. */
    public List<LearningSession> getSessions(CareerCategory category, UUID hostId) {
        List<LearningSession> found = hostId != null
                ? sessions.findByHostIdOrderByStartsAtDesc(hostId)
                : sessions.findByCancelledFalseAndStartsAtAfterOrderByStartsAtAsc(Instant.now().minus(RECENT));
        if (category != null) {
            found = found.stream().filter(s -> s.getCareerCategory() == category).toList();
        }
        return withSeats(found);
    }

    public LearningSession getSession(UUID sessionId) {
        LearningSession session = sessions.findById(sessionId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that session."));
        return session.withSeatsTaken((int) seats.countBySessionId(sessionId));
    }

    public List<Seat> getSeats(UUID sessionId) {
        getSession(sessionId);
        return seats.findBySessionIdOrderByReservedAtAsc(sessionId);
    }

    public List<LearningSession> getUserSessions(UUID userId) {
        Set<UUID> ids = seats.findByUserId(userId).stream().map(Seat::getSessionId).collect(Collectors.toSet());
        return ids.isEmpty() ? List.of() : withSeats(sessions.findByIdInOrderByStartsAtDesc(ids));
    }

    @Transactional
    public Seat reserveSeat(UUID sessionId, Actor actor) {
        LearningSession session = getSession(sessionId);

        if (!LEARNER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Seats are for Members and Experts.");
        }
        if (session.getHostId().equals(actor.id())) {
            throw new NotAllowedException("You're hosting this session.");
        }
        if (!session.isOpen()) {
            throw new NotAllowedException(session.isCancelled()
                    ? "This session was cancelled."
                    : "This session has already started.");
        }
        if (seats.findBySessionIdAndUserId(sessionId, actor.id()).isPresent()) {
            throw new NotAllowedException("You already have a seat.");
        }
        if (session.getSeatsTaken() >= session.getCapacity()) {
            throw new NotAllowedException("This session is full.");
        }

        if (session.getPrice() > 0) {
            throw new NotAllowedException("This is a paid session. Pay for your seat to reserve it.");
        }
        Seat seat = seats.save(new Seat(sessionId, actor.id(), actor.displayName(), session.getPrice(), session.getCurrency(),
                session.getPlatformFeeCents(), session.getHostEarningsCents()));
        notifier.send(session.getHostId(), actor.displayName() + " took a seat in “" + session.getTitle() + "”.",
                "/learn/" + sessionId);
        return seat;
    }

    @Transactional
    public void releaseSeat(UUID sessionId, Actor actor) {
        LearningSession session = getSession(sessionId);
        Seat seat = seats.findBySessionIdAndUserId(sessionId, actor.id())
                .orElseThrow(() -> new NotFoundException("You don't have a seat in this session."));
        if (!session.isOpen()) {
            throw new NotAllowedException(session.isCancelled()
                    ? "This session was cancelled, so there's no seat to give up."
                    : "Seats can't be given up once the session has started.");
        }
        if (seat.isPaid()) {
            payments.refund("SESSION_SEAT", sessionId, actor.id(), "You gave up your seat before the session");
        }
        seats.delete(seat);
    }

    public SessionAccess getAccess(UUID sessionId, Actor actor) {
        LearningSession session = getSession(sessionId);
        boolean host = session.getHostId().equals(actor.id());
        if (!host && seats.findBySessionIdAndUserId(sessionId, actor.id()).isEmpty()) {
            throw new NotAllowedException("Reserve a seat to get the meeting link.");
        }
        if (session.isCancelled()) {
            throw new NotAllowedException("This session was cancelled.");
        }
        return new SessionAccess(session.getMeetingLink());
    }

    @Transactional
    public LearningSession cancelSession(UUID sessionId, Actor actor) {
        LearningSession session = getSession(sessionId);
        if (!session.getHostId().equals(actor.id())) {
            throw new NotAllowedException("Only the host can cancel this session.");
        }
        if (!session.isOpen()) {
            throw new NotAllowedException(session.isCancelled()
                    ? "This session is already cancelled."
                    : "A session can't be cancelled once it has started.");
        }
        session.cancel();
        payments.refund("SESSION_SEAT", sessionId, null, "The host cancelled the session");
        tellSeatHolders(session, "“" + session.getTitle() + "” was cancelled by the host.");
        return sessions.save(session).withSeatsTaken(session.getSeatsTaken());
    }

    /** For the payment service: what a seat costs, if this person can have one now. */
    public java.util.Map<String, Object> quoteSeat(UUID sessionId, UUID payerId, String role) {
        LearningSession session = getSession(sessionId);
        requireSeatAvailable(session, payerId, role);
        if (session.getPrice() <= 0) throw new NotAllowedException("This session is free.");
        return java.util.Map.of("price", session.getPrice(), "currency", session.getCurrency(), "payeeId", session.getHostId().toString(),
                "title", session.getTitle(), "endsAt", session.getStartsAt().plusSeconds(session.getDurationMinutes() * 60L).toString());
    }

    /** The payment service reporting a paid seat. If it's gone in the meantime, the payment is refunded. */
    @Transactional
    public Seat addPaidSeat(UUID sessionId, UUID userId, String name) {
        LearningSession session = getSession(sessionId);
        requireSeatAvailable(session, userId, "MEMBER");
        Seat seat = new Seat(sessionId, userId, name, session.getPrice(), session.getCurrency(),
                session.getPlatformFeeCents(), session.getHostEarningsCents());
        seat.markPaid();
        Seat saved = seats.save(seat);
        notifier.send(session.getHostId(), name + " paid for a seat in “" + session.getTitle() + "”.", "/learn/" + sessionId);
        return saved;
    }

    private void requireSeatAvailable(LearningSession session, UUID userId, String role) {
        if (!LEARNER_ROLES.contains(role)) throw new NotAllowedException("Seats are for Members and Experts.");
        if (session.getHostId().equals(userId)) throw new NotAllowedException("You're hosting this session.");
        if (!session.isOpen()) {
            throw new NotAllowedException(session.isCancelled() ? "This session was cancelled." : "This session has already started.");
        }
        if (seats.findBySessionIdAndUserId(session.getId(), userId).isPresent()) throw new NotAllowedException("You already have a seat.");
        if (session.getSeatsTaken() >= session.getCapacity()) throw new NotAllowedException("This session is full.");
    }

    private static String currencyOf(String currency) {
        return currency == null || currency.isBlank() ? "USD" : currency;
    }

    private static int checkedPrice(int price, String currency) {
        if (price > FeePolicy.maxPrice(currency)) {
            throw new NotAllowedException("RWF".equals(currency)
                    ? "Sessions cost at most " + FeePolicy.MAX_PRICE_RWF + " RWF."
                    : "Sessions cost at most $" + FeePolicy.MAX_PRICE_USD + ".");
        }
        return price;
    }

    private void tellSeatHolders(LearningSession session, String message) {
        seats.findBySessionIdOrderByReservedAtAsc(session.getId())
                .forEach(seat -> notifier.send(seat.getUserId(), message, "/learn/" + session.getId()));
    }

    private List<LearningSession> withSeats(List<LearningSession> found) {
        Map<UUID, Long> counts = seats.countBySession().stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
        found.forEach(s -> s.withSeatsTaken(counts.getOrDefault(s.getId(), 0L).intValue()));
        return found;
    }
}

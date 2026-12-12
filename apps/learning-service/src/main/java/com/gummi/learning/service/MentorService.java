package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.MentorRequests;
import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.MentorCheckIn;
import com.gummi.learning.model.MentorOffer;
import com.gummi.learning.model.Mentorship;
import com.gummi.learning.model.Mentorship.Status;
import com.gummi.learning.repository.MentorCheckInRepository;
import com.gummi.learning.repository.MentorOfferRepository;
import com.gummi.learning.repository.MentorshipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Supporting new members: Experts, and Professionals in a field, take a few people at a time.
 * A new member asks with what they're working towards; once accepted, the two keep a private log
 * of check-ins. When it ends, the member says whether it helped, and that becomes the mentor's record.
 */
@Service
public class MentorService {

    static final int MAX_OFFERS = 3;
    static final int MAX_OPEN_ASKS = 3;
    static final int MAX_ACTIVE_AS_MENTEE = 2;
    static final Duration DECLINE_COOLDOWN = Duration.ofDays(30);
    private static final int RECORD_CHECKS = 20;

    private final MentorOfferRepository offers;
    private final MentorshipRepository mentorships;
    private final MentorCheckInRepository checkIns;
    private final ProfessionalClient professionals;
    private final ProofClient proofs;
    private final Notifier notifier;

    public MentorService(MentorOfferRepository offers, MentorshipRepository mentorships, MentorCheckInRepository checkIns,
                         ProfessionalClient professionals, ProofClient proofs, Notifier notifier) {
        this.offers = offers;
        this.mentorships = mentorships;
        this.checkIns = checkIns;
        this.professionals = professionals;
        this.proofs = proofs;
        this.notifier = notifier;
    }

    /** What the public sees about a mentor: the offer and plain counts, never who they mentored. */
    public record OfferCard(MentorOffer offer, int spotsLeft, int mentored, int helped) {
    }

    public record Thanks(String menteeName, String thanks, Instant endedAt) {
    }

    public record OfferView(OfferCard card, int wentOnToProfessional, List<Thanks> thanks) {
    }

    public record Line(Mentorship mentorship, int checkIns, Instant lastCheckIn) {
    }

    public record Mine(List<Line> asMentee, List<Line> asMentor, List<OfferCard> offers, List<String> canMentorIn) {
    }

    public record Work(UUID id, String title, boolean verified, Instant createdAt, boolean sinceStart) {
    }

    public record Detail(Mentorship mentorship, boolean mentor, List<MentorCheckIn> checkIns, List<Work> menteeWork,
                         MentorOffer offer) {
    }

    // ---- Reading ----

    /** Open offers, people with room first, then by how many said it helped. */
    public List<OfferCard> list(CareerCategory career) {
        List<MentorOffer> open = career == null ? offers.findByOpenTrue() : offers.findByOpenTrueAndCareer(career);
        return cards(open).stream()
                .sorted(Comparator.comparing((OfferCard c) -> c.spotsLeft() > 0).reversed()
                        .thenComparing(Comparator.comparingInt(OfferCard::helped).reversed())
                        .thenComparing(c -> c.offer().getCreatedAt()))
                .toList();
    }

    public OfferView offer(UUID offerId) {
        MentorOffer offer = findOffer(offerId);
        OfferCard card = cards(List.of(offer)).get(0);
        List<Mentorship> ended = mentorships.findByMentorIdIn(List.of(offer.getMentorId())).stream()
                .filter(m -> m.getCareer() == offer.getCareer() && m.getStatus() == Status.ENDED)
                .sorted(Comparator.comparing(Mentorship::getEndedAt).reversed())
                .toList();
        int professional = 0;
        for (Mentorship m : ended.stream().limit(RECORD_CHECKS).toList()) {
            if (safeCareers(m.getMenteeId()).contains(offer.getCareer().name())) professional++;
        }
        List<Thanks> thanks = ended.stream()
                .filter(m -> m.isThanksPublic() && m.getThanks() != null)
                .limit(6)
                .map(m -> new Thanks(firstName(m.getMenteeName()), m.getThanks(), m.getEndedAt()))
                .toList();
        return new OfferView(card, professional, thanks);
    }

    /** Everything someone has going on in mentoring, from both sides, and where they could mentor. */
    public Mine mine(Actor actor) {
        List<Mentorship> asMentee = mentorships.findByMenteeIdOrderByAskedAtDesc(actor.id());
        List<Mentorship> asMentor = mentorships.findByMentorIdOrderByAskedAtDesc(actor.id()).stream()
                .filter(m -> m.getStatus() != Status.DECLINED)
                .toList();
        Map<UUID, Object[]> summary = new HashMap<>();
        List<UUID> ids = new ArrayList<>();
        asMentee.forEach(m -> ids.add(m.getId()));
        asMentor.forEach(m -> ids.add(m.getId()));
        if (!ids.isEmpty()) {
            for (Object[] row : checkIns.summarize(ids)) summary.put((UUID) row[0], row);
        }
        return new Mine(lines(asMentee, summary), lines(asMentor, summary),
                cards(offers.findByMentorIdOrderByCreatedAtAsc(actor.id())), canMentorIn(actor));
    }

    /** One mentorship, for the two people in it. */
    public Detail detail(UUID mentorshipId, UUID userId) {
        Mentorship m = findMentorship(mentorshipId);
        if (!m.involves(userId)) throw new NotFoundException("We couldn't find that mentorship.");
        boolean mentor = m.getMentorId().equals(userId);
        if (!mentor && m.getStatus() == Status.DECLINED) {
            // The mentee sees that it didn't happen, and nothing more.
            return new Detail(m, false, List.of(), List.of(), offers.findById(m.getOfferId()).orElse(null));
        }
        List<Work> work = List.of();
        try {
            Instant since = m.getStartedAt() == null ? m.getAskedAt() : m.getStartedAt();
            work = proofs.proofsOf(m.getMenteeId()).stream()
                    .sorted(Comparator.comparing(ProofClient.ProofLine::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .limit(8)
                    .map(p -> new Work(p.id(), p.title(), p.verified(), p.createdAt(),
                            p.createdAt() != null && p.createdAt().isAfter(since)))
                    .toList();
        } catch (RuntimeException e) {
            // Their work is a help, not a requirement; the page still works without it.
        }
        return new Detail(m, mentor, checkIns.findByMentorshipIdOrderByCreatedAtAsc(mentorshipId), work,
                offers.findById(m.getOfferId()).orElse(null));
    }

    // ---- Offering to mentor ----

    @Transactional
    public OfferCard saveOffer(MentorRequests.Offer request) {
        Actor actor = request.actor();
        if (!canMentorIn(actor).contains(request.career().name())) {
            throw new NotAllowedException("MEMBER".equals(actor.role())
                    ? "Mentors are Experts, or Professionals in the field. Pass Gummi's checks in this field to mentor here."
                    : "Mentoring is for Experts and Professionals.");
        }
        MentorOffer offer = offers.findByMentorIdAndCareer(actor.id(), request.career()).orElse(null);
        if (offer == null) {
            if (offers.findByMentorIdOrderByCreatedAtAsc(actor.id()).size() >= MAX_OFFERS) {
                throw new NotAllowedException("You can mentor in up to " + MAX_OFFERS + " fields.");
            }
            offer = new MentorOffer(actor.id(), request.career());
        }
        offer.describe(actor.displayName(), actor.role(), request.about(), request.spots(), request.open());
        return cards(List.of(offers.save(offer))).get(0);
    }

    // ---- Asking for a mentor ----

    @Transactional
    public Mentorship ask(UUID offerId, MentorRequests.Ask request) {
        Actor actor = request.actor();
        MentorOffer offer = findOffer(offerId);
        if (offer.getMentorId().equals(actor.id())) throw new NotAllowedException("This is your own offer.");
        if (!"MEMBER".equals(actor.role())) {
            throw new NotAllowedException("Mentoring is for members finding their feet. You could offer to mentor instead.");
        }
        if (!offer.isOpen()) throw new NotAllowedException(offer.getMentorName() + " isn't taking anyone new right now.");
        if (safeCareers(actor.id()).contains(offer.getCareer().name())) {
            throw new NotAllowedException("You're already a Professional in this field, so you could mentor here instead.");
        }

        List<Mentorship> mine = mentorships.findByMenteeIdOrderByAskedAtDesc(actor.id());
        for (Mentorship m : mine) {
            if (!m.getMentorId().equals(offer.getMentorId())) continue;
            if (m.isOpen()) {
                throw new NotAllowedException(m.getStatus() == Status.ACTIVE
                        ? "You're already working with " + offer.getMentorName() + "."
                        : "You've already asked " + offer.getMentorName() + ". They'll answer soon.");
            }
            if (m.getStatus() == Status.DECLINED && m.getEndedAt().isAfter(Instant.now().minus(DECLINE_COOLDOWN))) {
                throw new NotAllowedException(offer.getMentorName() + " can't take you on right now. Try another mentor in this field.");
            }
        }
        if (mine.stream().filter(m -> m.getStatus() == Status.ASKED).count() >= MAX_OPEN_ASKS) {
            throw new NotAllowedException("You have " + MAX_OPEN_ASKS + " asks waiting. Wait for an answer, or take one back.");
        }
        if (mine.stream().filter(m -> m.getStatus() == Status.ACTIVE).count() >= MAX_ACTIVE_AS_MENTEE) {
            throw new NotAllowedException("You already have " + MAX_ACTIVE_AS_MENTEE + " mentors. End one before asking another.");
        }
        if (request.proofId() != null) {
            boolean theirs = proofs.proofsOf(actor.id()).stream().anyMatch(p -> p.id().equals(request.proofId()));
            if (!theirs) throw new NotAllowedException("Choose one of your own proofs.");
        }

        Mentorship saved = mentorships.save(new Mentorship(offer, actor.id(), actor.displayName(), request.goal(), request.proofId()));
        notifier.send(offer.getMentorId(), actor.displayName() + " asked you to mentor them in "
                + label(offer.getCareer()) + ".", "/learn/mentoring/" + saved.getId());
        return saved;
    }

    @Transactional
    public Mentorship answer(UUID mentorshipId, Actor actor, boolean accept) {
        Mentorship m = findMentorship(mentorshipId);
        if (!m.getMentorId().equals(actor.id())) throw new NotAllowedException("Only the mentor can answer.");
        if (m.getStatus() != Status.ASKED) throw new NotAllowedException("This ask has already been answered.");
        if (accept) {
            MentorOffer offer = findOffer(m.getOfferId());
            int active = mentorships.findByOfferIdAndStatus(offer.getId(), Status.ACTIVE).size();
            if (active >= offer.getSpots()) {
                throw new NotAllowedException("All your spots are taken. End a mentorship, or make room for one more, first.");
            }
            m.accept();
            notifier.send(m.getMenteeId(), m.getMentorName() + " said yes. Say hello and plan your first talk.",
                    "/learn/mentoring/" + m.getId());
        } else {
            m.decline();
            notifier.send(m.getMenteeId(), m.getMentorName() + " can't take you on right now. Other mentors in "
                    + label(m.getCareer()) + " might.", "/learn/mentors?career=" + m.getCareer().name());
        }
        return mentorships.save(m);
    }

    /** The member takes an unanswered ask back. Nothing is kept. */
    @Transactional
    public void withdraw(UUID mentorshipId, Actor actor) {
        Mentorship m = findMentorship(mentorshipId);
        if (!m.getMenteeId().equals(actor.id())) throw new NotAllowedException("Only the person who asked can take it back.");
        if (m.getStatus() != Status.ASKED) throw new NotAllowedException("This ask has already been answered.");
        mentorships.delete(m);
    }

    // ---- Working together ----

    @Transactional
    public MentorCheckIn checkIn(UUID mentorshipId, MentorRequests.Note request) {
        Actor actor = request.actor();
        Mentorship m = findMentorship(mentorshipId);
        if (!m.involves(actor.id())) throw new NotFoundException("We couldn't find that mentorship.");
        if (m.getStatus() != Status.ACTIVE) throw new NotAllowedException("Check-ins are for mentorships that are going on.");
        MentorCheckIn saved = checkIns.save(new MentorCheckIn(m.getId(), actor.id(), actor.displayName(), request.note()));
        UUID other = m.getMentorId().equals(actor.id()) ? m.getMenteeId() : m.getMentorId();
        notifier.send(other, actor.displayName() + " wrote a check-in.", "/learn/mentoring/" + m.getId());
        return saved;
    }

    /** Either of them can end it. The member can say whether it helped, now or later. */
    @Transactional
    public Mentorship end(UUID mentorshipId, MentorRequests.End request) {
        Actor actor = request.actor();
        Mentorship m = findMentorship(mentorshipId);
        if (!m.involves(actor.id())) throw new NotFoundException("We couldn't find that mentorship.");
        boolean mentee = m.getMenteeId().equals(actor.id());

        if (m.getStatus() == Status.ACTIVE) {
            m.end(actor.id());
            UUID other = mentee ? m.getMentorId() : m.getMenteeId();
            notifier.send(other, actor.displayName() + " ended your mentorship"
                    + (mentee ? "." : ". Tell them whether it helped."), "/learn/mentoring/" + m.getId());
        } else if (m.getStatus() != Status.ENDED) {
            throw new NotAllowedException("This mentorship hasn't started.");
        } else if (!mentee) {
            throw new NotAllowedException("This mentorship has already ended.");
        } else if (m.getHelpful() != null) {
            throw new NotAllowedException("You've already said how it went.");
        }

        if (mentee && request.helpful() != null) {
            m.feedback(request.helpful(), request.thanks(), request.thanksPublic());
        }
        return mentorships.save(m);
    }

    // ---- Helpers ----

    /** Experts can mentor in any field; members only where they've passed Gummi's checks. */
    List<String> canMentorIn(Actor actor) {
        if ("EXPERT".equals(actor.role())) return Arrays.stream(CareerCategory.values()).map(Enum::name).toList();
        if (!"MEMBER".equals(actor.role())) return List.of();
        return safeCareers(actor.id());
    }

    private List<OfferCard> cards(List<MentorOffer> list) {
        if (list.isEmpty()) return List.of();
        Set<UUID> mentorIds = list.stream().map(MentorOffer::getMentorId).collect(Collectors.toSet());
        Map<UUID, List<Mentorship>> byOffer = mentorships.findByMentorIdIn(mentorIds).stream()
                .collect(Collectors.groupingBy(Mentorship::getOfferId));
        List<OfferCard> result = new ArrayList<>();
        for (MentorOffer offer : list) {
            List<Mentorship> theirs = byOffer.getOrDefault(offer.getId(), List.of());
            int active = (int) theirs.stream().filter(m -> m.getStatus() == Status.ACTIVE).count();
            int mentored = (int) theirs.stream().filter(m -> m.getStatus() == Status.ACTIVE || m.getStatus() == Status.ENDED).count();
            int helped = (int) theirs.stream().filter(m -> Boolean.TRUE.equals(m.getHelpful())).count();
            result.add(new OfferCard(offer, Math.max(0, offer.getSpots() - active), mentored, helped));
        }
        return result;
    }

    private static List<Line> lines(List<Mentorship> list, Map<UUID, Object[]> summary) {
        return list.stream().map(m -> {
            Object[] row = summary.get(m.getId());
            return new Line(m, row == null ? 0 : ((Number) row[1]).intValue(), row == null ? null : (Instant) row[2]);
        }).toList();
    }

    private List<String> safeCareers(UUID userId) {
        try {
            return professionals.careersOf(userId);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private MentorOffer findOffer(UUID id) {
        return offers.findById(id).orElseThrow(() -> new NotFoundException("We couldn't find that mentor."));
    }

    private Mentorship findMentorship(UUID id) {
        return mentorships.findById(id).orElseThrow(() -> new NotFoundException("We couldn't find that mentorship."));
    }

    private static String firstName(String name) {
        if (name == null || name.isBlank()) return "A member";
        return name.trim().split("\\s+")[0];
    }

    private static String label(CareerCategory career) {
        return career.name().replace('_', ' ').toLowerCase(Locale.ROOT);
    }
}

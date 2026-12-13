package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.DeskRequests;
import com.gummi.opportunity.dto.HiringDesk;
import com.gummi.opportunity.model.*;
import com.gummi.opportunity.repository.ApplicantNoteRepository;
import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import com.gummi.opportunity.repository.TalentInviteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * The poster's hiring desk: every role on one page, who has waited too long, and private notes on
 * applicants. Notes sit beside the blind review, never inside it: they're keyed by application and
 * shown only to the poster.
 */
@Service
public class HiringDeskService {

    static final int NEW_DAYS = 5;
    static final int OFFER_DAYS = 7;
    static final int STALLED_DAYS = 14;
    static final int RECENT_DAYS = 90;
    static final int MAX_ROLES = 30;

    private final OpportunityRepository opportunities;
    private final ApplicationRepository applications;
    private final TalentInviteRepository invites;
    private final ApplicantNoteRepository notes;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public HiringDeskService(OpportunityRepository opportunities, ApplicationRepository applications,
                             TalentInviteRepository invites, ApplicantNoteRepository notes) {
        this(opportunities, applications, invites, notes, Clock.systemUTC());
    }

    HiringDeskService(OpportunityRepository opportunities, ApplicationRepository applications,
                      TalentInviteRepository invites, ApplicantNoteRepository notes, Clock clock) {
        this.opportunities = opportunities;
        this.applications = applications;
        this.invites = invites;
        this.notes = notes;
        this.clock = clock;
    }

    public HiringDesk desk(Actor actor) {
        requirePosterRole(actor);
        Instant now = clock.instant();
        Instant recent = now.minus(Duration.ofDays(RECENT_DAYS));

        // Open roles, then roles closed in the last 90 days.
        List<Opportunity> roles = opportunities.findByPosterIdOrderByCreatedAtDesc(actor.id()).stream()
                .filter(o -> !o.isClosed() || o.getCreatedAt().isAfter(recent))
                .sorted(Comparator.comparing(Opportunity::isClosed))
                .limit(MAX_ROLES)
                .toList();
        if (roles.isEmpty()) return new HiringDesk(new HiringDesk.Totals(0, 0, 0, 0), List.of(), List.of(), List.of());

        Map<UUID, List<Application>> byRole = applications.findByOpportunityIdInOrderByCreatedAtAsc(
                        roles.stream().map(Opportunity::getId).toList()).stream()
                .collect(Collectors.groupingBy(Application::getOpportunityId));
        List<TalentInvite> sent = invites.findByPosterIdOrderBySentAtDesc(actor.id());
        Map<UUID, Integer> ratings = new HashMap<>();
        List<UUID> allIds = byRole.values().stream().flatMap(List::stream).map(Application::getId).toList();
        if (!allIds.isEmpty()) {
            notes.findByApplicationIdIn(allIds).forEach(n -> { if (n.getRating() != null) ratings.put(n.getApplicationId(), n.getRating()); });
        }

        List<HiringDesk.Role> roleViews = new ArrayList<>();
        List<HiringDesk.Attention> attention = new ArrayList<>();
        List<HiringDesk.Interview> interviews = new ArrayList<>();
        int active = 0, hires = 0;
        for (Opportunity o : roles) {
            List<Application> list = byRole.getOrDefault(o.getId(), List.of());
            Map<ApplicationStatus, Integer> stages = new EnumMap<>(ApplicationStatus.class);
            for (ApplicationStatus s : ApplicationStatus.values()) stages.put(s, 0);
            Set<UUID> applicants = new HashSet<>();
            for (int i = 0; i < list.size(); i++) {
                Application a = list.get(i);
                applicants.add(a.getApplicantId());
                stages.merge(a.getStatus(), 1, Integer::sum);
                if (!a.getStatus().isFinal()) active++;
                if (a.getStatus() == ApplicationStatus.ACCEPTED && a.getUpdatedAt().isAfter(recent)) hires++;
                // After an interview, the wait is counted from the interview, and a decision is due sooner.
                boolean interviewed = a.getStatus() == ApplicationStatus.SHORTLISTED && a.getInterviewAt() != null
                        && !a.getInterviewAt().isAfter(now);
                long days = Duration.between(interviewed ? a.getInterviewAt() : a.getUpdatedAt(), now).toDays();
                String reason = switch (a.getStatus()) {
                    case APPLIED -> days >= NEW_DAYS ? "NEW" : null;
                    case OFFERED -> days >= OFFER_DAYS ? "OFFER" : null;
                    case SHORTLISTED -> a.getInterviewAskedOther() != null && a.getInterviewOptions().isEmpty()
                            && a.getInterviewAt() == null ? "TIMES"
                            : (a.getInterviewAt() != null && a.getInterviewAt().isAfter(now))
                                    || !a.getInterviewOptions().isEmpty() ? null
                            : interviewed ? (days >= NEW_DAYS ? "INTERVIEWED" : null)
                            : days >= STALLED_DAYS ? "STALLED" : null;
                    default -> null;
                };
                if (a.getStatus() == ApplicationStatus.SHORTLISTED && !o.isClosed()) {
                    String state = a.getInterviewAt() != null ? (a.getInterviewAt().isAfter(now) ? "BOOKED" : null)
                            : !a.getInterviewOptions().isEmpty() ? "WAITING"
                            : a.getInterviewAskedOther() != null ? "ASKED" : null;
                    if (state != null) {
                        interviews.add(new HiringDesk.Interview(a.getId(), o.getId(), o.getTitle(), a.getApplicantName(), state,
                                "BOOKED".equals(state) ? a.getInterviewAt() : null, a.getInterviewWhere(),
                                "ASKED".equals(state) && !a.getInterviewAskedOther().isBlank() ? a.getInterviewAskedOther() : null));
                    }
                }
                if (reason != null) {
                    String label = a.isRevealed() && a.getApplicantName() != null ? a.getApplicantName() : "Applicant " + (i + 1);
                    attention.add(new HiringDesk.Attention(a.getId(), o.getId(), o.getTitle(), label, a.getStatus(), reason, days,
                            ratings.get(a.getId())));
                }
            }
            List<TalentInvite> forRole = sent.stream().filter(t -> t.getOpportunityId().equals(o.getId())).toList();
            int invitedApplied = (int) forRole.stream().filter(t -> applicants.contains(t.getUserId())).count();
            roleViews.add(new HiringDesk.Role(o.getId(), o.getTitle(), o.getType(), o.isClosed(), o.getCreatedAt(), stages,
                    forRole.size(), invitedApplied));
        }
        // Longest wait first; offers before the rest when equal, since someone is holding a decision.
        attention.sort(Comparator.comparingLong(HiringDesk.Attention::days).reversed()
                .thenComparing(a -> !"OFFER".equals(a.reason())));
        int openRoles = (int) roles.stream().filter(o -> !o.isClosed()).count();
        int waitingOnYou = (int) attention.stream().filter(a -> !"OFFER".equals(a.reason())).count();
        // Booked ones by time; ones still being arranged after, those needing the poster first.
        interviews.sort(Comparator.comparing((HiringDesk.Interview i) -> i.at() == null)
                .thenComparing(i -> i.at() == null ? Instant.MAX : i.at())
                .thenComparing(i -> !"ASKED".equals(i.state())));
        return new HiringDesk(new HiringDesk.Totals(openRoles, active, waitingOnYou, hires), roleViews, attention, interviews);
    }

    /** Private notes for one of the poster's roles, keyed by application. */
    public Map<UUID, ApplicantNote> notesFor(UUID opportunityId, Actor actor) {
        Opportunity opportunity = opportunities.findById(opportunityId)
                .orElseThrow(() -> new NotFoundException("Opportunity not found"));
        requireOwner(opportunity, actor);
        List<UUID> ids = applications.findByOpportunityIdOrderByCreatedAtAsc(opportunityId).stream().map(Application::getId).toList();
        if (ids.isEmpty()) return Map.of();
        return notes.findByApplicationIdIn(ids).stream()
                .collect(Collectors.toMap(ApplicantNote::getApplicationId, n -> n, (a, b) -> a, LinkedHashMap::new));
    }

    /** Saves the poster's rating and note on one application. Clearing both removes it. */
    @Transactional
    public ApplicantNote saveNote(UUID applicationId, DeskRequests.Note request) {
        Application application = applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Application not found"));
        Opportunity opportunity = opportunities.findById(application.getOpportunityId())
                .orElseThrow(() -> new NotFoundException("Opportunity not found"));
        requireOwner(opportunity, request.actor());
        ApplicantNote note = notes.findById(applicationId).orElseGet(() -> new ApplicantNote(applicationId, request.actorId()));
        note.update(request.rating(), request.note());
        if (note.isEmpty()) {
            notes.findById(applicationId).ifPresent(notes::delete);
            return note;
        }
        return notes.save(note);
    }

    private static void requirePosterRole(Actor actor) {
        if (!TalentService.POSTER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("The hiring desk is for organizations, partners and experts.");
        }
    }

    private static void requireOwner(Opportunity opportunity, Actor actor) {
        if (!opportunity.getPosterId().equals(actor.id())) {
            throw new NotAllowedException("Only the person who posted this can do that.");
        }
    }
}

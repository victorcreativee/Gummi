package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.*;
import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.ApplicationStatus;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.model.OpportunityType;
import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

import static com.gummi.opportunity.model.ApplicationStatus.*;

@Service
public class OpportunityService {

    private static final Set<String> POSTER_ROLES = Set.of("ORGANIZATION", "PARTNER", "EXPERT");
    private static final Set<String> APPLICANT_ROLES = Set.of("MEMBER", "EXPERT");

    /** Where the poster can move an application from each status. */
    private static final Map<ApplicationStatus, Set<ApplicationStatus>> POSTER_MOVES = Map.of(
            APPLIED, Set.of(SHORTLISTED, OFFERED, DECLINED),
            SHORTLISTED, Set.of(OFFERED, DECLINED)
    );

    private final OpportunityRepository opportunities;
    private final ApplicationRepository applications;
    private final TrustClient trust;
    private final Notifier notifier;
    private final OpportunityAlerts alerts;

    public OpportunityService(
            OpportunityRepository opportunities,
            ApplicationRepository applications,
            TrustClient trust,
            Notifier notifier,
            OpportunityAlerts alerts
    ) {
        this.opportunities = opportunities;
        this.applications = applications;
        this.trust = trust;
        this.notifier = notifier;
        this.alerts = alerts;
    }

    public Opportunity createOpportunity(CreateOpportunityRequest request) {
        Actor actor = request.actor();
        if (!POSTER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Opportunities are offered by Organizations, Partners and Experts.");
        }

        Opportunity opportunity = new Opportunity();
        opportunity.setType(request.type());
        opportunity.setTitle(request.title());
        opportunity.setDescription(request.description());
        opportunity.setCareerCategory(request.careerCategory());
        opportunity.setLocation(request.location());
        opportunity.setCompensation(request.compensation());
        opportunity.setMinVerifiedProofs(request.minVerifiedProofs());
        opportunity.setMinCollaborationScore(request.minCollaborationScore());
        opportunity.setClosesOn(request.closesOn());
        opportunity.setPosterId(actor.id());
        opportunity.setPosterName(actor.displayName());
        opportunity.setPosterRole(actor.role());
        Opportunity saved = opportunities.save(opportunity);
        alerts.announce(saved);
        return saved.withApplicationCount(0);
    }

    /**
     * The poster can edit while the opportunity is open. Once someone has applied, the type and
     * the requirements stay as they were, so nobody is judged against rules that changed later.
     */
    @Transactional
    public Opportunity updateOpportunity(UUID opportunityId, UpdateOpportunityRequest request) {
        Opportunity opportunity = getOpportunity(opportunityId);
        requirePoster(opportunity, request.actor());
        if (!opportunity.isOpen()) {
            throw new NotAllowedException("A closed opportunity can't be edited.");
        }
        if (opportunity.getApplicationCount() > 0) {
            boolean sameRules = request.type() == opportunity.getType()
                    && Objects.equals(orZero(request.minVerifiedProofs()), orZero(opportunity.getMinVerifiedProofs()))
                    && Objects.equals(request.minCollaborationScore(), opportunity.getMinCollaborationScore());
            if (!sameRules) {
                throw new NotAllowedException("People have already applied, so the type and requirements can't change.");
            }
        }
        opportunity.setType(request.type());
        opportunity.setTitle(request.title());
        opportunity.setDescription(request.description());
        opportunity.setCareerCategory(request.careerCategory());
        opportunity.setLocation(request.location());
        opportunity.setCompensation(request.compensation());
        opportunity.setMinVerifiedProofs(request.minVerifiedProofs());
        opportunity.setMinCollaborationScore(request.minCollaborationScore());
        opportunity.setClosesOn(request.closesOn());
        return opportunities.save(opportunity).withApplicationCount(opportunity.getApplicationCount());
    }

    private static int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    /** Open opportunities, newest first; or everything one poster has offered. */
    public List<Opportunity> getOpportunities(OpportunityType type, UUID posterId) {
        List<Opportunity> found = posterId != null
                ? opportunities.findByPosterIdOrderByCreatedAtDesc(posterId)
                : opportunities.findByClosedFalseOrderByCreatedAtDesc().stream().filter(Opportunity::isOpen).toList();
        if (type != null) {
            found = found.stream().filter(o -> o.getType() == type).toList();
        }
        Map<UUID, Long> counts = applications.countByOpportunity().stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
        found.forEach(o -> o.withApplicationCount(counts.getOrDefault(o.getId(), 0L).intValue()));
        return found;
    }

    public Opportunity getOpportunity(UUID opportunityId) {
        Opportunity opportunity = opportunities.findById(opportunityId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that opportunity."));
        return opportunity.withApplicationCount(
                applications.findByOpportunityIdOrderByCreatedAtAsc(opportunityId).size());
    }

    public TrustSnapshot getTrust(UUID userId) {
        return trust.trustOf(userId);
    }

    public Eligibility getEligibility(UUID opportunityId, UUID userId) {
        Opportunity opportunity = getOpportunity(opportunityId);
        TrustSnapshot snapshot = trust.trustOf(userId);
        List<String> missing = opportunity.missingFor(snapshot);
        return new Eligibility(missing.isEmpty(), missing, snapshot);
    }

    @Transactional
    public Application apply(UUID opportunityId, ApplyRequest request) {
        Actor actor = request.actor();
        Opportunity opportunity = getOpportunity(opportunityId);

        if (!APPLICANT_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Opportunities are for Members and Experts.");
        }
        if (opportunity.getPosterId().equals(actor.id())) {
            throw new NotAllowedException("You posted this opportunity.");
        }
        if (!opportunity.isOpen()) {
            throw new NotAllowedException("This opportunity has closed.");
        }
        if (applications.existsByOpportunityIdAndApplicantId(opportunityId, actor.id())) {
            throw new NotAllowedException("You've already applied.");
        }
        if ("MEMBER".equals(actor.role())
                && !trust.professionalCareersOf(actor.id()).contains(opportunity.getCareerCategory().name())) {
            throw new NotAllowedException("This opens to Professionals in this career. Get evaluated first.");
        }

        TrustSnapshot snapshot = trust.trustOf(actor.id());
        List<String> missing = opportunity.missingFor(snapshot);
        if (!missing.isEmpty()) {
            throw new NotAllowedException("This opportunity unlocks with " + String.join(" and ", missing) + ".");
        }

        List<UUID> proofIds = request.proofIds() == null ? List.of() : request.proofIds().stream().distinct().toList();
        if (!proofIds.isEmpty() && !trust.proofIdsOf(actor.id()).containsAll(proofIds)) {
            throw new NotAllowedException("You can only attach your own proofs.");
        }

        Application application = new Application();
        application.setOpportunityId(opportunityId);
        application.setApplicantId(actor.id());
        application.setApplicantName(actor.displayName());
        application.setNote(request.note());
        application.setProofIds(proofIds);
        application.recordTrust(snapshot);
        Application saved = applications.save(application);
        // No name: the poster first reads applications on the work alone.
        notifier.send(opportunity.getPosterId(), "Someone new applied to “" + opportunity.getTitle() + "”.",
                linkTo(opportunity));
        return saved;
    }

    /** The poster's view of who applied. Notes are private, so this needs the poster's token. */
    public List<ReviewedApplication> getApplications(UUID opportunityId, Actor actor) {
        requirePoster(getOpportunity(opportunityId), actor);
        List<Application> list = applications.findByOpportunityIdOrderByCreatedAtAsc(opportunityId);
        Map<UUID, TrustClient.ProofLine> proofsById = trust.proofsOf(
                        list.stream().filter(a -> !a.getProofIds().isEmpty()).map(Application::getApplicantId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(TrustClient.ProofLine::id, p -> p, (a, b) -> a));
        List<ReviewedApplication> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Application a = list.get(i);
            List<ReviewedApplication.Evidence> evidence = a.getProofIds().stream()
                    .map(id -> proofsById.get(UUID.fromString(id)))
                    .filter(p -> p != null && p.userId().equals(a.getApplicantId()))
                    .map(p -> new ReviewedApplication.Evidence(p.id(), p.title(), p.career(), p.tools(), p.verified()))
                    .toList();
            result.add(ReviewedApplication.of(a, i + 1, evidence));
        }
        return result;
    }

    public List<MyApplication> getMyApplications(Actor actor) {
        List<Application> mine = applications.findByApplicantIdOrderByUpdatedAtDesc(actor.id());
        Map<UUID, Opportunity> byId = opportunities.findAllById(
                        mine.stream().map(Application::getOpportunityId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Opportunity::getId, o -> o));
        return mine.stream()
                .filter(a -> byId.containsKey(a.getOpportunityId()))
                .map(a -> MyApplication.of(a, byId.get(a.getOpportunityId())))
                .toList();
    }

    /** Poster moves an application along: shortlist, offer or decline. */
    @Transactional
    public Application decide(UUID applicationId, StatusRequest request) {
        Application application = findApplication(applicationId);
        Opportunity opportunity = getOpportunity(application.getOpportunityId());
        requirePoster(opportunity, request.actor());

        if (!POSTER_MOVES.getOrDefault(application.getStatus(), Set.of()).contains(request.status())) {
            throw new NotAllowedException(application.getStatus().isFinal()
                    ? "This application is already settled."
                    : "That isn't a next step for this application.");
        }
        if (request.status() == OFFERED) {
            application.setOfferMessage(request.message());
        }
        if (request.status() == DECLINED) {
            application.setDeclineNote(request.message());
        }
        application.moveTo(request.status());
        String title = "“" + opportunity.getTitle() + "”";
        notifier.send(application.getApplicantId(), switch (request.status()) {
            case SHORTLISTED -> "You're shortlisted for " + title + ".";
            case OFFERED -> opportunity.getPosterName() + " made you an offer for " + title + ".";
            default -> "Your application to " + title + " wasn't successful this time."
                    + (application.getDeclineNote() != null ? " " + opportunity.getPosterName() + " left you a note." : "");
        }, linkTo(opportunity));
        return applications.save(application);
    }

    /** Applicant accepts an offer, or withdraws at any point before it's settled. */
    @Transactional
    public Application respond(UUID applicationId, StatusRequest request) {
        Application application = findApplication(applicationId);
        if (!application.getApplicantId().equals(request.actor().id())) {
            throw new NotAllowedException("This isn't your application.");
        }
        if (application.getStatus().isFinal()) {
            throw new NotAllowedException("This application is already settled.");
        }
        if (request.status() == ACCEPTED && application.getStatus() != OFFERED) {
            throw new NotAllowedException("You can accept once you've been made an offer.");
        }
        if (request.status() != ACCEPTED && request.status() != WITHDRAWN) {
            throw new NotAllowedException("You can accept an offer or withdraw.");
        }
        application.moveTo(request.status());
        Opportunity opportunity = getOpportunity(application.getOpportunityId());
        String who = application.isRevealed() ? application.getApplicantName() : "An applicant";
        notifier.send(opportunity.getPosterId(), who
                        + (request.status() == ACCEPTED ? " accepted your offer for “" : " withdrew from “")
                        + opportunity.getTitle() + "”.",
                linkTo(opportunity));
        return applications.save(application);
    }

    @Transactional
    public Opportunity close(UUID opportunityId, Actor actor, String note) {
        Opportunity opportunity = getOpportunity(opportunityId);
        requirePoster(opportunity, actor);
        if (opportunity.isClosed()) {
            throw new NotAllowedException("This opportunity is already closed.");
        }
        opportunity.close();
        // Nobody is left waiting: everyone not yet offered gets an answer, with the poster's note if there is one.
        for (Application a : applications.findByOpportunityIdOrderByCreatedAtAsc(opportunityId)) {
            if (a.getStatus() != APPLIED && a.getStatus() != SHORTLISTED) continue;
            a.setDeclineNote(note);
            a.moveTo(DECLINED);
            applications.save(a);
            notifier.send(a.getApplicantId(), "“" + opportunity.getTitle() + "” has closed, and your application wasn't successful this time."
                    + (a.getDeclineNote() != null ? " " + opportunity.getPosterName() + " left you a note." : ""), linkTo(opportunity));
        }
        return opportunities.save(opportunity).withApplicationCount(opportunity.getApplicationCount());
    }

    private static String linkTo(Opportunity opportunity) {
        return "/opportunities/" + opportunity.getId();
    }

    private Application findApplication(UUID applicationId) {
        return applications.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that application."));
    }

    private void requirePoster(Opportunity opportunity, Actor actor) {
        if (!opportunity.getPosterId().equals(actor.id())) {
            throw new NotAllowedException("Only the person who posted this can do that.");
        }
    }
}

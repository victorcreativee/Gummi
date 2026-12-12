package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.MyTalent;
import com.gummi.opportunity.dto.TalentRequests;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.model.TalentInvite;
import com.gummi.opportunity.model.TalentList;
import com.gummi.opportunity.model.TalentPick;
import com.gummi.opportunity.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** Shortlists and invitations for people hiring from talent search. */
@Service
public class TalentService {

    static final Set<String> POSTER_ROLES = Set.of("ORGANIZATION", "PARTNER", "EXPERT");
    static final int MAX_LISTS = 10;
    static final int MAX_PICKS = 100;
    static final int INVITES_PER_DAY = 20;

    private final TalentListRepository lists;
    private final TalentPickRepository picks;
    private final TalentInviteRepository invites;
    private final OpportunityRepository opportunities;
    private final ApplicationRepository applications;
    private final Notifier notifier;

    public TalentService(TalentListRepository lists, TalentPickRepository picks, TalentInviteRepository invites,
                         OpportunityRepository opportunities, ApplicationRepository applications, Notifier notifier) {
        this.lists = lists;
        this.picks = picks;
        this.invites = invites;
        this.opportunities = opportunities;
        this.applications = applications;
        this.notifier = notifier;
    }

    public MyTalent mine(Actor actor) {
        requirePoster(actor);
        List<TalentList> owned = lists.findByOwnerIdOrderByCreatedAtAsc(actor.id());
        Map<UUID, List<MyTalent.PickView>> byList = owned.isEmpty() ? Map.of()
                : picks.findByListIdInOrderByAddedAtDesc(owned.stream().map(TalentList::getId).toList()).stream()
                .collect(Collectors.groupingBy(TalentPick::getListId, LinkedHashMap::new, Collectors.mapping(
                        p -> new MyTalent.PickView(p.getUserId(), p.getName(), p.getNote(), p.getAddedAt()), Collectors.toList())));

        List<TalentInvite> sent = invites.findByPosterIdOrderBySentAtDesc(actor.id());
        Map<UUID, String> titles = new HashMap<>();
        opportunities.findAllById(sent.stream().map(TalentInvite::getOpportunityId).collect(Collectors.toSet()))
                .forEach(o -> titles.put(o.getId(), o.getTitle()));

        return new MyTalent(
                owned.stream().map(l -> new MyTalent.ListView(l.getId(), l.getName(), l.getCreatedAt(),
                        byList.getOrDefault(l.getId(), List.of()))).toList(),
                sent.stream().map(i -> new MyTalent.InviteView(i.getOpportunityId(),
                        titles.getOrDefault(i.getOpportunityId(), "A removed opportunity"), i.getUserId(), i.getSentAt(),
                        applications.existsByOpportunityIdAndApplicantId(i.getOpportunityId(), i.getUserId()))).toList(),
                invitesLeft(actor.id()));
    }

    @Transactional
    public TalentList createList(TalentRequests.NewList request) {
        Actor actor = request.actor();
        requirePoster(actor);
        String name = request.name().trim();
        if (lists.countByOwnerId(actor.id()) >= MAX_LISTS) {
            throw new NotAllowedException("You can keep " + MAX_LISTS + " lists. Remove one you're done with first.");
        }
        if (lists.existsByOwnerIdAndNameIgnoreCase(actor.id(), name)) {
            throw new NotAllowedException("You already have a list called “" + name + "”.");
        }
        return lists.save(new TalentList(actor.id(), name));
    }

    @Transactional
    public void removeList(UUID listId, Actor actor) {
        TalentList list = owned(listId, actor);
        picks.deleteByListId(list.getId());
        lists.delete(list);
    }

    @Transactional
    public TalentPick savePick(UUID listId, TalentRequests.Pick request) {
        TalentList list = owned(listId, request.actor());
        if (request.userId().equals(request.actorId())) {
            throw new NotAllowedException("You can't shortlist yourself.");
        }
        TalentPick pick = picks.findByListIdAndUserId(list.getId(), request.userId()).orElseGet(() -> {
            if (picks.countByListId(list.getId()) >= MAX_PICKS) {
                throw new NotAllowedException("A list holds " + MAX_PICKS + " people. Start another list.");
            }
            return new TalentPick(list.getId(), request.userId());
        });
        String name = request.name() == null || request.name().isBlank() ? "GUMMI member" : request.name().trim();
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        pick.describe(name, note);
        return picks.save(pick);
    }

    @Transactional
    public void removePick(UUID listId, TalentRequests.Unpick request) {
        TalentList list = owned(listId, request.actor());
        picks.findByListIdAndUserId(list.getId(), request.userId()).ifPresent(picks::delete);
    }

    @Transactional
    public TalentInvite invite(TalentRequests.Invite request) {
        Actor actor = request.actor();
        requirePoster(actor);
        Opportunity opportunity = opportunities.findById(request.opportunityId())
                .orElseThrow(() -> new NotFoundException("Opportunity not found"));
        if (!opportunity.getPosterId().equals(actor.id())) {
            throw new NotAllowedException("You can only invite people to opportunities you posted.");
        }
        if (!opportunity.isOpen()) {
            throw new NotAllowedException("This opportunity has closed.");
        }
        if (request.userId().equals(actor.id())) {
            throw new NotAllowedException("You can't invite yourself.");
        }
        if (applications.existsByOpportunityIdAndApplicantId(opportunity.getId(), request.userId())) {
            throw new NotAllowedException("They've already applied.");
        }
        if (invites.existsByOpportunityIdAndUserId(opportunity.getId(), request.userId())) {
            throw new NotAllowedException("You've already invited them to this one.");
        }
        if (invitesLeft(actor.id()) <= 0) {
            throw new NotAllowedException("You've sent " + INVITES_PER_DAY + " invitations today. Send more tomorrow.");
        }

        TalentInvite invite = invites.save(new TalentInvite(opportunity.getId(), request.userId(), actor.id()));
        notifier.send(request.userId(), actor.displayName() + " invited you to apply to “" + opportunity.getTitle()
                + "”. Applications are reviewed without names first.", "/opportunities/" + opportunity.getId());
        return invite;
    }

    /** Counts only, for the person's own reach page: never who shortlisted them. */
    public Map<String, Long> statsOf(UUID userId) {
        List<TalentInvite> received = invites.findByUserId(userId);
        long applied = received.stream()
                .filter(i -> applications.existsByOpportunityIdAndApplicantId(i.getOpportunityId(), userId)).count();
        return Map.of("shortlistedBy", picks.countShortlistersOf(userId), "invites", (long) received.size(), "appliedAfterInvite", applied);
    }

    private int invitesLeft(UUID posterId) {
        long today = invites.countByPosterIdAndSentAtAfter(posterId, Instant.now().minus(Duration.ofDays(1)));
        return (int) Math.max(0, INVITES_PER_DAY - today);
    }

    private TalentList owned(UUID listId, Actor actor) {
        requirePoster(actor);
        return lists.findById(listId)
                .filter(l -> l.getOwnerId().equals(actor.id()))
                .orElseThrow(() -> new NotFoundException("List not found"));
    }

    private static void requirePoster(Actor actor) {
        if (actor == null || actor.id() == null || !POSTER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Talent search is for Organizations, Partners and Experts.");
        }
    }
}

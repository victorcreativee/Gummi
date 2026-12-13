package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.AlertRequests;
import com.gummi.opportunity.dto.TrustSnapshot;
import com.gummi.opportunity.model.CareerCategory;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.model.OpportunityAlert;
import com.gummi.opportunity.repository.OpportunityAlertRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * People follow up to four fields. When a new opportunity is posted in one, the followers who could
 * apply right now (Professional in the field for Members, and trust that meets its asks) are told, so a role reaches the people who can take it without anyone
 * having to know the poster.
 */
@Service
public class OpportunityAlerts {

    private static final Logger log = LoggerFactory.getLogger(OpportunityAlerts.class);
    static final int MAX_CAREERS = 4;
    /** Each follower costs a trust lookup, so one posting tells at most this many. */
    static final int MAX_ANNOUNCED = 200;
    private static final Set<String> FOLLOWER_ROLES = Set.of("MEMBER", "EXPERT");

    private final OpportunityAlertRepository alerts;
    private final TrustClient trust;
    private final Notifier notifier;
    private final Executor background;

    @Autowired
    public OpportunityAlerts(OpportunityAlertRepository alerts, TrustClient trust, Notifier notifier) {
        this(alerts, trust, notifier, Executors.newVirtualThreadPerTaskExecutor());
    }

    OpportunityAlerts(OpportunityAlertRepository alerts, TrustClient trust, Notifier notifier, Executor background) {
        this.alerts = alerts;
        this.trust = trust;
        this.notifier = notifier;
        this.background = background;
    }

    public AlertRequests.View mine(Actor actor) {
        boolean canFollow = FOLLOWER_ROLES.contains(actor.role());
        List<CareerCategory> careers = canFollow
                ? alerts.findById(actor.id()).map(OpportunityAlert::getCareers).orElse(List.of())
                : List.of();
        return new AlertRequests.View(canFollow, careers, MAX_CAREERS);
    }

    public AlertRequests.View update(AlertRequests.Update request) {
        Actor actor = request.actor();
        if (!FOLLOWER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Alerts are for Members and Experts, who can apply to opportunities.");
        }
        List<CareerCategory> chosen = request.careers().stream().distinct().toList();
        if (chosen.contains(null)) {
            throw new BadRequestException("Choose fields from the list.");
        }
        if (chosen.size() > MAX_CAREERS) {
            throw new BadRequestException("Follow up to " + MAX_CAREERS + " fields.");
        }
        if (chosen.isEmpty()) {
            alerts.deleteById(actor.id());
        } else {
            OpportunityAlert alert = alerts.findById(actor.id()).orElseGet(() -> new OpportunityAlert(actor.id()));
            alert.setCareers(chosen);
            alert.setRole(actor.role());
            alerts.save(alert);
        }
        return mine(actor);
    }

    /** Called once a new opportunity is saved. Works in the background so posting never waits on it. */
    public void announce(Opportunity opportunity) {
        background.execute(() -> {
            try {
                tellFollowers(opportunity);
            } catch (RuntimeException e) {
                log.warn("Could not announce opportunity {}: {}", opportunity.getId(), e.getMessage());
            }
        });
    }

    private void tellFollowers(Opportunity opportunity) {
        CareerCategory career = opportunity.getCareerCategory();
        List<OpportunityAlert> followers = alerts.findByCareersContainingOrderByUpdatedAtAsc(
                career.name(), PageRequest.of(0, MAX_ANNOUNCED));
        String message = "New in " + label(career) + ": “" + opportunity.getTitle() + "” from "
                + opportunity.getPosterName() + ". You already qualify to apply.";
        String link = "/opportunities/" + opportunity.getId();

        for (OpportunityAlert follower : followers) {
            if (!follower.follows(career) || follower.getUserId().equals(opportunity.getPosterId())) continue;
            if (qualifies(opportunity, follower)) {
                notifier.send(follower.getUserId(), message, link);
            }
        }
    }

    /** When trust can't be read, nobody is told they qualify. */
    private boolean qualifies(Opportunity opportunity, OpportunityAlert follower) {
        try {
            if (!follower.isExpert() && !trust.professionalCareersOf(follower.getUserId())
                    .contains(opportunity.getCareerCategory().name())) {
                return false;
            }
            TrustSnapshot snapshot = trust.trustOf(follower.getUserId());
            return opportunity.missingFor(snapshot).isEmpty();
        } catch (RuntimeException e) {
            return false;
        }
    }

    static String label(CareerCategory career) {
        return switch (career) {
            case SOFTWARE_ENGINEERING -> "Software Engineering";
            case WEB_MOBILE_DEVELOPMENT -> "Web & Mobile Development";
            case CREATIVE_DESIGN -> "Creative & Visual Design";
            case GRAPHIC_DESIGN -> "Graphic Design";
            case FILM_MAKING -> "Film Making";
            case ANIMATION -> "Animation";
            case MOTION_DESIGN -> "Motion Design";
            case TECH_SCIENCE -> "Science & Technology Innovation";
        };
    }
}

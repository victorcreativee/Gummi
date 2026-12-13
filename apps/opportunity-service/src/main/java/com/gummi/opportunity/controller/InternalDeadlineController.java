package com.gummi.opportunity.controller;

import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** For other services only: the gateway has no route to /internal. */
@RestController
public class InternalDeadlineController {

    /** One lookup asks about at most this many. */
    private static final int MAX_IDS = 500;

    private final OpportunityRepository opportunities;
    private final ApplicationRepository applications;

    public InternalDeadlineController(OpportunityRepository opportunities, ApplicationRepository applications) {
        this.opportunities = opportunities;
        this.applications = applications;
    }

    public record Deadline(UUID id, String title, boolean open, LocalDate closesOn, Set<UUID> actedIds) {
    }

    /** For deadline reminders: when each one closes, and who already applied (they need no reminder). */
    @PostMapping("/internal/opportunities/deadlines")
    public List<Deadline> deadlines(@RequestBody Map<String, List<UUID>> body) {
        List<UUID> ids = body.getOrDefault("ids", List.of()).stream().filter(Objects::nonNull).distinct().limit(MAX_IDS).toList();
        if (ids.isEmpty()) return List.of();
        Map<UUID, Set<UUID>> applied = applications.findByOpportunityIdInOrderByCreatedAtAsc(ids).stream()
                .collect(Collectors.groupingBy(Application::getOpportunityId,
                        Collectors.mapping(Application::getApplicantId, Collectors.toSet())));
        return opportunities.findAllById(ids).stream()
                .map(o -> new Deadline(o.getId(), o.getTitle(), o.isOpen(), o.getClosesOn(),
                        applied.getOrDefault(o.getId(), Set.of())))
                .toList();
    }
}

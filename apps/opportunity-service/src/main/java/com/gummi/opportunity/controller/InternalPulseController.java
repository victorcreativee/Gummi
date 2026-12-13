package com.gummi.opportunity.controller;

import com.gummi.opportunity.repository.ApplicationRepository;
import com.gummi.opportunity.repository.OpportunityRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** For the admin pulse only: when things happened, never who. The gateway has no public route to /internal. */
@RestController
public class InternalPulseController {

    private final OpportunityRepository opportunities;
    private final ApplicationRepository applications;

    public InternalPulseController(OpportunityRepository opportunities, ApplicationRepository applications) {
        this.opportunities = opportunities;
        this.applications = applications;
    }

    @GetMapping("/internal/pulse")
    public Map<String, List<Instant>> pulse(@RequestParam Instant since) {
        Map<String, List<Instant>> times = new LinkedHashMap<>();
        times.put("opportunitiesPosted", opportunities.postedSince(since));
        times.put("applications", applications.appliedSince(since));
        times.put("hires", applications.hiredSince(since));
        return times;
    }
}

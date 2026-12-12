package com.gummi.opportunity.controller;

import com.gummi.opportunity.service.TalentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/** For other services only: the gateway has no route to /internal. */
@RestController
public class InternalHiringController {

    private final TalentService talent;

    public InternalHiringController(TalentService talent) {
        this.talent = talent;
    }

    /** Counts for a person's own reach page. Never who. */
    @GetMapping("/internal/hiring/stats/{userId}")
    public Map<String, Long> stats(@PathVariable UUID userId) {
        return talent.statsOf(userId);
    }
}

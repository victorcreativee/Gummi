package com.gummi.opportunity.controller;

import com.gummi.opportunity.dto.ActorRequest;
import com.gummi.opportunity.dto.AlertRequests;
import com.gummi.opportunity.service.OpportunityAlerts;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** Someone's own opportunity alerts. Private, so POST. */
@RestController
@RequestMapping("/api/opportunities/alerts")
public class AlertController {

    private final OpportunityAlerts alerts;

    public AlertController(OpportunityAlerts alerts) {
        this.alerts = alerts;
    }

    @PostMapping
    public AlertRequests.View mine(@Valid @RequestBody ActorRequest request) {
        return alerts.mine(request.actor());
    }

    @PostMapping("/update")
    public AlertRequests.View update(@Valid @RequestBody AlertRequests.Update request) {
        return alerts.update(request);
    }
}

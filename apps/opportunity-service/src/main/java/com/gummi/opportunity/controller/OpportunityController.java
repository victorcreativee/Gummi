package com.gummi.opportunity.controller;

import com.gummi.opportunity.dto.*;
import com.gummi.opportunity.model.Application;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.model.OpportunityType;
import com.gummi.opportunity.service.OpportunityService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/opportunities")
public class OpportunityController {

    private final OpportunityService opportunityService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.gummi.opportunity.service.InterviewScheduler interviews;

    public OpportunityController(OpportunityService opportunityService) {
        this.opportunityService = opportunityService;
    }

    @GetMapping
    public List<Opportunity> getOpportunities(
            @RequestParam(required = false) OpportunityType type,
            @RequestParam(required = false) UUID posterId
    ) {
        return opportunityService.getOpportunities(type, posterId);
    }

    @PostMapping
    public Opportunity createOpportunity(@Valid @RequestBody CreateOpportunityRequest request) {
        return opportunityService.createOpportunity(request);
    }

    /** Verified proofs and collaboration score are already public on profiles. */
    @GetMapping("/trust/{userId}")
    public TrustSnapshot getTrust(@PathVariable UUID userId) {
        return opportunityService.getTrust(userId);
    }

    @GetMapping("/{opportunityId}")
    public Opportunity getOpportunity(@PathVariable UUID opportunityId) {
        return opportunityService.getOpportunity(opportunityId);
    }

    @PutMapping("/{opportunityId}")
    public Opportunity updateOpportunity(@PathVariable UUID opportunityId, @Valid @RequestBody UpdateOpportunityRequest request) {
        return opportunityService.updateOpportunity(opportunityId, request);
    }

    @GetMapping("/{opportunityId}/eligibility/{userId}")
    public Eligibility getEligibility(@PathVariable UUID opportunityId, @PathVariable UUID userId) {
        return opportunityService.getEligibility(opportunityId, userId);
    }

    @PostMapping("/{opportunityId}/applications")
    public Application apply(@PathVariable UUID opportunityId, @Valid @RequestBody ApplyRequest request) {
        return opportunityService.apply(opportunityId, request);
    }

    /** POSTs so the gateway checks the token: applications are private to both sides. */
    @PostMapping("/{opportunityId}/applications/list")
    public List<com.gummi.opportunity.dto.ReviewedApplication> getApplications(@PathVariable UUID opportunityId, @Valid @RequestBody ActorRequest request) {
        return opportunityService.getApplications(opportunityId, request.actor());
    }

    @PostMapping("/applications/mine")
    public List<MyApplication> getMyApplications(@Valid @RequestBody ActorRequest request) {
        return opportunityService.getMyApplications(request.actor());
    }

    @PostMapping("/applications/{applicationId}/decision")
    public com.gummi.opportunity.dto.ReviewedApplication decide(@PathVariable UUID applicationId, @Valid @RequestBody StatusRequest request) {
        // The poster gets back the application as they're allowed to see it: no name until shortlisted.
        Application saved = opportunityService.decide(applicationId, request);
        return opportunityService.getApplications(saved.getOpportunityId(), request.actor()).stream()
                .filter(a -> a.id().equals(saved.getId()))
                .findFirst()
                .orElseThrow();
    }

    @PostMapping("/applications/{applicationId}/interview")
    public com.gummi.opportunity.dto.ReviewedApplication proposeInterview(@PathVariable UUID applicationId,
            @Valid @RequestBody com.gummi.opportunity.dto.InterviewRequests.Propose request) {
        Application saved = interviews.propose(applicationId, request);
        return opportunityService.getApplications(saved.getOpportunityId(), request.actor()).stream()
                .filter(a -> a.id().equals(saved.getId()))
                .findFirst()
                .orElseThrow();
    }

    @PostMapping("/applications/{applicationId}/interview/reply")
    public Application replyToInterview(@PathVariable UUID applicationId,
            @Valid @RequestBody com.gummi.opportunity.dto.InterviewRequests.Reply request) {
        return interviews.reply(applicationId, request);
    }

    @PostMapping("/applications/{applicationId}/response")
    public Application respond(@PathVariable UUID applicationId, @Valid @RequestBody StatusRequest request) {
        return opportunityService.respond(applicationId, request);
    }

    @PostMapping("/{opportunityId}/close")
    public Opportunity close(@PathVariable UUID opportunityId, @Valid @RequestBody com.gummi.opportunity.dto.CloseRequest request) {
        return opportunityService.close(opportunityId, request.actor(), request.message());
    }
}

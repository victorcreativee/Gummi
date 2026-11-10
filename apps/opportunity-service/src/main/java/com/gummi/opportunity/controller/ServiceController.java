package com.gummi.opportunity.controller;

import com.gummi.opportunity.dto.*;
import com.gummi.opportunity.model.CareerCategory;
import com.gummi.opportunity.model.ServiceOffer;
import com.gummi.opportunity.model.ServiceRequest;
import com.gummi.opportunity.service.ServiceMarket;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceMarket market;

    public ServiceController(ServiceMarket market) {
        this.market = market;
    }

    @GetMapping
    public List<ServiceOffer> list(@RequestParam(required = false) CareerCategory career, @RequestParam(required = false) UUID ownerId) {
        return market.list(career, ownerId);
    }

    @GetMapping("/{serviceId}")
    public ServiceOffer get(@PathVariable UUID serviceId) {
        return market.get(serviceId);
    }

    @GetMapping("/{serviceId}/reviews")
    public List<ServiceReview> reviews(@PathVariable UUID serviceId) {
        return market.reviews(serviceId);
    }

    @PostMapping
    public ServiceOffer create(@Valid @RequestBody ServiceInput input) {
        return market.create(input);
    }

    @PutMapping("/{serviceId}")
    public ServiceOffer update(@PathVariable UUID serviceId, @Valid @RequestBody ServiceInput input) {
        return market.update(serviceId, input);
    }

    @PostMapping("/{serviceId}/active")
    public ServiceOffer setActive(@PathVariable UUID serviceId, @Valid @RequestBody ServiceAction action) {
        return market.setActive(serviceId, action);
    }

    @PostMapping("/{serviceId}/requests")
    public ServiceRequest request(@PathVariable UUID serviceId, @Valid @RequestBody ServiceAction action) {
        return market.request(serviceId, action);
    }

    /** POSTs so the gateway checks the token: requests are private to the two people in them. */
    @PostMapping("/requests/mine")
    public MyServiceRequests mine(@Valid @RequestBody ActorRequest request) {
        return market.mine(request.actor());
    }

    @PostMapping("/requests/{requestId}/view")
    public ServiceThread thread(@PathVariable UUID requestId, @Valid @RequestBody ActorRequest request) {
        return market.thread(requestId, request.actor());
    }

    @PostMapping("/requests/{requestId}/messages")
    public ServiceThread message(@PathVariable UUID requestId, @Valid @RequestBody ServiceAction action) {
        return market.message(requestId, action);
    }

    @PostMapping("/requests/{requestId}/status")
    public ServiceThread move(@PathVariable UUID requestId, @Valid @RequestBody ServiceAction action) {
        return market.move(requestId, action);
    }

    @PostMapping("/requests/{requestId}/review")
    public ServiceThread review(@PathVariable UUID requestId, @Valid @RequestBody ServiceAction action) {
        return market.review(requestId, action);
    }
}

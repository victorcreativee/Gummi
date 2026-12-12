package com.gummi.opportunity.controller;

import com.gummi.opportunity.service.ServiceMarket;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Service to service: only the gateway's admin routes reach this, after checking for an admin. */
@RestController
public class ServiceAdminController {

    private final ServiceMarket market;

    public ServiceAdminController(ServiceMarket market) {
        this.market = market;
    }

    @PostMapping("/internal/admin/services/{serviceId}/remove")
    public Map<String, Object> remove(@PathVariable UUID serviceId) {
        var service = market.remove(serviceId);
        return Map.of("success", true, "ownerId", service.getOwnerId().toString(), "title", service.getTitle());
    }
}

package com.gummi.opportunity.controller;

import com.gummi.opportunity.service.ServiceMarket;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Service to service: the payment service asks prices and reports payments here. No gateway route. */
@RestController
@RequestMapping("/internal/payments/service-requests")
public class ServicePaymentController {

    private final ServiceMarket market;

    public ServicePaymentController(ServiceMarket market) {
        this.market = market;
    }

    @GetMapping("/{requestId}/quote")
    public Map<String, Object> quote(@PathVariable UUID requestId, @RequestParam UUID payerId) {
        return market.quote(requestId, payerId);
    }

    @PostMapping("/{requestId}/payment")
    public Map<String, Object> payment(@PathVariable UUID requestId, @RequestBody Map<String, String> body) {
        market.paymentChanged(requestId, body.get("payment"));
        return Map.of("success", true);
    }
}

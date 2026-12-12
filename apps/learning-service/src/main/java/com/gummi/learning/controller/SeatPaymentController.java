package com.gummi.learning.controller;

import com.gummi.learning.service.LearningService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Service to service: the payment service asks seat prices and reports paid seats here. No gateway route. */
@RestController
@RequestMapping("/internal/payments/sessions")
public class SeatPaymentController {

    private final LearningService learning;

    public SeatPaymentController(LearningService learning) {
        this.learning = learning;
    }

    @GetMapping("/{sessionId}/quote")
    public Map<String, Object> quote(@PathVariable UUID sessionId, @RequestParam UUID payerId, @RequestParam String role) {
        return learning.quoteSeat(sessionId, payerId, role);
    }

    @PostMapping("/{sessionId}/seats")
    public Map<String, Object> paidSeat(@PathVariable UUID sessionId, @RequestBody Map<String, String> body) {
        learning.addPaidSeat(sessionId, UUID.fromString(body.get("userId")), body.get("name"));
        return Map.of("success", true);
    }
}

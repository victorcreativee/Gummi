package com.gummi.payment.controller;

import com.gummi.payment.dto.MyMoney;
import com.gummi.payment.dto.PaymentRequest;
import com.gummi.payment.model.Payment;
import com.gummi.payment.model.Payout;
import com.gummi.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class PaymentController {

    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping("/api/payments/checkout")
    public Map<String, Object> checkout(@Valid @RequestBody PaymentRequest request) {
        return payments.checkout(request);
    }

    @PostMapping("/api/payments/confirm")
    public Map<String, Object> confirm(@Valid @RequestBody PaymentRequest request) {
        return summary(payments.confirm(request));
    }

    @PostMapping("/api/payments/test/complete")
    public Map<String, Object> completeTest(@Valid @RequestBody PaymentRequest request) {
        return summary(payments.completeTest(request));
    }

    @PostMapping("/api/payments/mine")
    public MyMoney mine(@Valid @RequestBody PaymentRequest request) {
        return payments.money(request.actorId());
    }

    @PostMapping("/api/payments/payout-method")
    public MyMoney setPayoutMethod(@Valid @RequestBody PaymentRequest request) {
        return payments.setPayoutMethod(request);
    }

    /** Called by Flutterwave, through the gateway, with no login: the shared secret header is the check. */
    @PostMapping("/api/payments/webhook/flutterwave")
    public ResponseEntity<Void> webhook(@RequestHeader(value = "verif-hash", required = false) String hash,
                                        @RequestBody Map<String, Object> body) {
        try {
            payments.webhook(hash, body);
            return ResponseEntity.ok().build();
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    /**
     * Pesapal's payment notice, through the gateway, with no login. It carries no signature, so it
     * only tells Gummi which payment to check with Pesapal. The reply is the shape Pesapal asks for.
     */
    @GetMapping("/api/payments/webhook/pesapal")
    public Map<String, Object> pesapalNotice(@RequestParam(value = "OrderTrackingId", required = false) String trackingId,
                                             @RequestParam(value = "OrderMerchantReference", required = false) String reference,
                                             @RequestParam(value = "OrderNotificationType", required = false) String type) {
        boolean known = payments.pesapalNotice(trackingId, reference);
        Map<String, Object> reply = new java.util.LinkedHashMap<>();
        reply.put("orderNotificationType", type == null ? "IPNCHANGE" : type);
        reply.put("orderTrackingId", trackingId);
        reply.put("orderMerchantReference", reference);
        reply.put("status", known ? 200 : 500);
        return reply;
    }

    /** Service to service only: the gateway has no route to these. */
    @PostMapping("/internal/payments/release")
    public Map<String, Object> release(@RequestBody Map<String, String> body) {
        payments.release(Payment.Purpose.valueOf(body.get("purpose")), UUID.fromString(body.get("purposeId")));
        return Map.of("success", true);
    }

    @PostMapping("/internal/payments/refund")
    public Map<String, Object> refund(@RequestBody Map<String, String> body) {
        payments.refund(Payment.Purpose.valueOf(body.get("purpose")), UUID.fromString(body.get("purposeId")),
                body.get("payerId") == null ? null : UUID.fromString(body.get("payerId")), body.get("reason"));
        return Map.of("success", true);
    }

    @PostMapping("/internal/admin/payouts")
    public List<Map<String, Object>> payouts() {
        return payments.payoutsForAdmin();
    }

    @PostMapping("/internal/admin/payouts/{payoutId}/sent")
    public Payout markSent(@PathVariable UUID payoutId, @RequestBody Map<String, String> body) {
        return payments.markSent(payoutId, body.get("reference"));
    }

    private static Map<String, Object> summary(Payment p) {
        String back = p.getPurpose() == Payment.Purpose.SERVICE_REQUEST ? "/services/requests/" + p.getPurposeId() : "/learn/" + p.getPurposeId();
        return Map.of("status", p.getStatus().name(), "title", p.getTitle(), "amount", p.getAmount(), "currency", p.getCurrency(), "back", back);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

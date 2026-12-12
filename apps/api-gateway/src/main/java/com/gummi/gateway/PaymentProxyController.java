package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

/** Payments. Who is paying, and their email for the receipt, always come from the token. */
@RestController
@RequestMapping("/api/payments")
public class PaymentProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.payment-url}")
    private String paymentUrl;

    public PaymentProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @PostMapping({"/checkout", "/confirm", "/test/complete", "/mine", "/payout-method"})
    public Object post(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        Map<String, Object> sent = body == null ? new HashMap<>() : new HashMap<>(body);
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        sent.put("actorEmail", actor.email());
        return restClient.post()
                .uri(paymentUrl + request.getRequestURI())
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Object.class);
    }

    /** Pesapal's notice is a plain GET with three ids; it's passed on exactly, and the answer comes back. */
    @GetMapping("/webhook/pesapal")
    public Object pesapalNotice(@RequestParam(value = "OrderTrackingId", required = false) String trackingId,
                                @RequestParam(value = "OrderMerchantReference", required = false) String reference,
                                @RequestParam(value = "OrderNotificationType", required = false) String type) {
        return restClient.get()
                .uri(paymentUrl + "/api/payments/webhook/pesapal?OrderTrackingId={t}&OrderMerchantReference={r}&OrderNotificationType={n}",
                        trackingId == null ? "" : trackingId, reference == null ? "" : reference, type == null ? "" : type)
                .retrieve()
                .body(Object.class);
    }

    /** Passed through as it came, with Flutterwave's secret header, for the payment service to check. */
    @PostMapping("/webhook/flutterwave")
    public ResponseEntity<Void> webhook(@RequestHeader(value = "verif-hash", required = false) String hash,
                                        @RequestBody Map<String, Object> body) {
        return restClient.post()
                .uri(paymentUrl + AuthInterceptor.WEBHOOK)
                .contentType(MediaType.APPLICATION_JSON)
                .headers(h -> {
                    if (hash != null) h.set("verif-hash", hash);
                })
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }
}

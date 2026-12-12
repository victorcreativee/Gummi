package com.gummi.opportunity.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells the payment service, which holds the money, to release or refund it. */
@Component
public class PaymentClient {

    private final RestClient restClient;
    private final String paymentUrl;

    public PaymentClient(RestClient.Builder builder, @Value("${gummi.services.payment-url}") String paymentUrl) {
        this.restClient = builder.build();
        this.paymentUrl = paymentUrl;
    }

    public void release(String purpose, UUID purposeId) {
        call("/internal/payments/release", Map.of("purpose", purpose, "purposeId", purposeId.toString()));
    }

    /** Refunds what's held. Without a payer, everyone who paid for this is refunded. */
    public void refund(String purpose, UUID purposeId, UUID payerId, String reason) {
        Map<String, String> body = new HashMap<>(Map.of("purpose", purpose, "purposeId", purposeId.toString(), "reason", reason));
        if (payerId != null) body.put("payerId", payerId.toString());
        call("/internal/payments/refund", body);
    }

    private void call(String path, Map<String, String> body) {
        try {
            restClient.post().uri(paymentUrl + path).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new NotAllowedException("The payment couldn't be updated just now. Try again in a moment.");
        }
    }
}

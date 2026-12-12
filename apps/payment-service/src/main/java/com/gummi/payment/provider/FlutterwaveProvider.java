package com.gummi.payment.provider;

import com.gummi.payment.model.Payment;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Flutterwave Standard (API v3): a hosted checkout, then a server-side check before anything is
 * given. Endpoints and fields follow developer.flutterwave.com: POST /payments, GET
 * /transactions/{id}/verify, GET /transactions/verify_by_reference, POST /transactions/{id}/refund.
 */
public class FlutterwaveProvider implements PaymentProvider {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;

    public FlutterwaveProvider(String baseUrl, String secretKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + secretKey)
                .build();
    }

    @Override
    public String name() {
        return "flutterwave";
    }

    @Override
    public Checkout checkout(Payment payment, String email, String name, String redirectUrl) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("tx_ref", payment.getTxRef());
        body.put("amount", payment.getAmount());
        body.put("currency", payment.getCurrency());
        body.put("redirect_url", redirectUrl);
        // Mobile money is how most people in Rwanda pay; cards work in both currencies.
        body.put("payment_options", "RWF".equals(payment.getCurrency()) ? "mobilemoneyrwanda, card" : "card");
        body.put("customer", Map.of("email", email, "name", name));
        body.put("customizations", Map.of("title", "Gummi", "description", payment.getTitle()));
        body.put("meta", Map.of("payment_id", payment.getId().toString()));
        Map<String, Object> response = call(() -> restClient.post().uri("/payments").contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(MAP));
        Object data = response.get("data");
        if (!"success".equals(response.get("status")) || !(data instanceof Map<?, ?> link) || link.get("link") == null) {
            throw new IllegalStateException("Flutterwave didn't return a payment link.");
        }
        return new Checkout(String.valueOf(link.get("link")), null);
    }

    @Override
    public Verified verify(String providerTxId, String txRef) {
        Map<String, Object> response = call(() -> providerTxId != null && !providerTxId.isBlank()
                ? restClient.get().uri("/transactions/{id}/verify", providerTxId).retrieve().body(MAP)
                : restClient.get().uri(uri -> uri.path("/transactions/verify_by_reference").queryParam("tx_ref", txRef).build())
                .retrieve().body(MAP));
        if (!(response.get("data") instanceof Map<?, ?> data)) {
            return new Verified(false, txRef, providerTxId, 0, null);
        }
        double amount = data.get("amount") instanceof Number n ? n.doubleValue() : 0;
        return new Verified("successful".equals(data.get("status")), String.valueOf(data.get("tx_ref")),
                String.valueOf(data.get("id")), amount, String.valueOf(data.get("currency")));
    }

    @Override
    public String refund(Payment payment) {
        // The amount is always sent: the docs describe it for partial refunds and don't promise what leaving it out does.
        call(() -> restClient.post().uri("/transactions/{id}/refund", payment.getProviderTxId())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", payment.getAmount(), "comments", "Gummi refund: " + payment.getTitle()))
                .retrieve().body(MAP));
        return null;
    }

    private static Map<String, Object> call(java.util.function.Supplier<Map<String, Object>> request) {
        try {
            Map<String, Object> response = request.get();
            return response == null ? Map.of() : response;
        } catch (RestClientResponseException e) {
            throw new IllegalStateException("Flutterwave said: " + e.getStatusCode().value());
        }
    }
}

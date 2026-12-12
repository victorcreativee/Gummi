package com.gummi.payment.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.UUID;

/**
 * The services that own what's being paid for. They decide the price and whether paying is
 * allowed; this service never takes an amount from the browser.
 */
@Component
public class DomainClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;
    private final String opportunityUrl;
    private final String learningUrl;
    private final String userUrl;

    public DomainClient(
            RestClient.Builder builder,
            @Value("${gummi.services.opportunity-url}") String opportunityUrl,
            @Value("${gummi.services.learning-url}") String learningUrl,
            @Value("${gummi.services.user-url}") String userUrl
    ) {
        this.restClient = builder.build();
        this.opportunityUrl = opportunityUrl;
        this.learningUrl = learningUrl;
        this.userUrl = userUrl;
    }

    /** What a payment is for, as its owner sees it: price, currency, payee, title and, for seats, when it ends. */
    public record Quote(int price, String currency, UUID payeeId, String title, String endsAt) {
    }

    public Quote quoteServiceRequest(UUID requestId, UUID payerId) {
        return quote(opportunityUrl + "/internal/payments/service-requests/" + requestId + "/quote?payerId=" + payerId);
    }

    public Quote quoteSeat(UUID sessionId, UUID payerId, String role) {
        return quote(learningUrl + "/internal/payments/sessions/" + sessionId + "/quote?payerId=" + payerId + "&role=" + role);
    }

    public void servicePaid(UUID requestId, String state) {
        post(opportunityUrl + "/internal/payments/service-requests/" + requestId + "/payment", Map.of("payment", state));
    }

    public void seatPaid(UUID sessionId, UUID userId, String name) {
        post(learningUrl + "/internal/payments/sessions/" + sessionId + "/seats", Map.of("userId", userId.toString(), "name", name));
    }

    /** Best effort: a notice that can't be sent never undoes a payment. */
    public void tell(UUID userId, String message, String link) {
        try {
            post(userUrl + "/internal/notifications", Map.of("userId", userId.toString(),
                    "message", message.length() > 300 ? message.substring(0, 299) + "…" : message, "link", link));
        } catch (RuntimeException ignored) {
            // The payment itself is what matters; the payer can see it on their payments page.
        }
    }

    private Quote quote(String url) {
        try {
            Map<String, Object> q = restClient.get().uri(url).retrieve().body(MAP);
            if (q == null) throw new IllegalArgumentException("We couldn't price this right now.");
            return new Quote(((Number) q.get("price")).intValue(), String.valueOf(q.get("currency")),
                    UUID.fromString(String.valueOf(q.get("payeeId"))), String.valueOf(q.get("title")),
                    q.get("endsAt") == null ? null : String.valueOf(q.get("endsAt")));
        } catch (RestClientResponseException e) {
            throw new IllegalArgumentException(messageOf(e));
        }
    }

    private void post(String url, Map<String, Object> body) {
        try {
            restClient.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw new IllegalArgumentException(messageOf(e));
        }
    }

    private static String messageOf(RestClientResponseException e) {
        String body = e.getResponseBodyAsString();
        int at = body.indexOf("\"message\":\"");
        if (at < 0) return "That can't be paid for right now.";
        int end = body.indexOf('"', at + 11);
        return end > at ? body.substring(at + 11, end) : "That can't be paid for right now.";
    }
}

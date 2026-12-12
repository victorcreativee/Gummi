package com.gummi.user.service;

import com.gummi.user.dto.Reach;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Asks the services that own proofs and hiring for what reach needs. Fails quietly. */
@Component
public class ReachClient {

    private final RestClient restClient;
    private final String proofUrl;
    private final String opportunityUrl;

    public ReachClient(@Value("${gummi.services.proof-url}") String proofUrl,
                       @Value("${gummi.services.opportunity-url}") String opportunityUrl) {
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(1000);
        timeouts.setReadTimeout(3000);
        this.restClient = RestClient.builder().requestFactory(timeouts).build();
        this.proofUrl = proofUrl;
        this.opportunityUrl = opportunityUrl;
    }

    /** The owner of a proof that still stands, or empty. */
    public Optional<UUID> proofOwner(UUID proofId) {
        try {
            Map<?, ?> proof = restClient.get().uri(proofUrl + "/api/proofs/{id}", proofId).retrieve().body(Map.class);
            if (proof == null || Boolean.TRUE.equals(proof.get("removed")) || proof.get("userId") == null) return Optional.empty();
            return Optional.of(UUID.fromString(String.valueOf(proof.get("userId"))));
        } catch (RestClientException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public Reach.Hiring hiring(UUID userId) {
        try {
            Map<?, ?> stats = restClient.get().uri(opportunityUrl + "/internal/hiring/stats/{id}", userId).retrieve().body(Map.class);
            if (stats == null) return null;
            return new Reach.Hiring(number(stats.get("shortlistedBy")), number(stats.get("invites")), number(stats.get("appliedAfterInvite")));
        } catch (RestClientException e) {
            return null;
        }
    }

    private static long number(Object value) {
        return value instanceof Number n ? n.longValue() : 0;
    }
}

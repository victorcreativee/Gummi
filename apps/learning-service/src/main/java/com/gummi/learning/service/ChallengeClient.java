package com.gummi.learning.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;
import java.util.UUID;

/** Reads challenges from the proof service, which owns them. */
@Component
public class ChallengeClient {

    private final RestClient restClient;
    private final String proofServiceUrl;

    public ChallengeClient(RestClient.Builder builder, @Value("${gummi.services.proof-url}") String proofServiceUrl) {
        this.restClient = builder.build();
        this.proofServiceUrl = proofServiceUrl;
    }

    /** The challenge, or null when it doesn't exist or can't be reached. */
    public Map<?, ?> find(UUID challengeId) {
        try {
            return restClient.get().uri(proofServiceUrl + "/api/challenges/{id}", challengeId).retrieve().body(Map.class);
        } catch (RestClientException e) {
            return null;
        }
    }

    /** The challenge's creator, or null when it doesn't exist. */
    public UUID creatorOf(UUID challengeId) {
        try {
            Map<?, ?> challenge = restClient.get()
                    .uri(proofServiceUrl + "/api/challenges/{id}", challengeId)
                    .retrieve()
                    .body(Map.class);
            Object creator = challenge == null ? null : challenge.get("creatorId");
            return creator == null ? null : UUID.fromString(creator.toString());
        } catch (RestClientException e) {
            return null;
        }
    }
}

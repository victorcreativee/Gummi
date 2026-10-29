package com.gummi.ai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;

/** Reads proofs, and the challenge a proof answers, from the proof service. */
@Component
public class ProofClient {

    private final RestClient restClient;
    private final String proofServiceUrl;

    public ProofClient(RestClient.Builder builder, @Value("${gummi.services.proof-url}") String proofServiceUrl) {
        this.restClient = builder.build();
        this.proofServiceUrl = proofServiceUrl;
    }

    public Map<String, Object> proof(UUID proofId) {
        return get("/api/proofs/{id}", proofId);
    }

    public Map<String, Object> challenge(Object challengeId) {
        return get("/api/challenges/{id}", challengeId);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> get(String path, Object id) {
        return restClient.get().uri(proofServiceUrl + path, id).retrieve().body(Map.class);
    }
}

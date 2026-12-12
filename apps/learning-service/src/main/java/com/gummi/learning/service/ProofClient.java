package com.gummi.learning.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Someone's public work, from the proof service, to see which path steps it completes. */
@Component
public class ProofClient {

    public record ProofLine(UUID id, UUID userId, String ownerName, String title, String career, String tools, boolean verified,
                            UUID challengeId, Instant createdAt) {
    }

    private final RestClient restClient;
    private final String proofUrl;

    public ProofClient(RestClient.Builder builder, @Value("${gummi.services.proof-url}") String proofUrl) {
        this.restClient = builder.build();
        this.proofUrl = proofUrl;
    }

    public List<ProofLine> proofsOf(UUID userId) {
        List<ProofLine> found = restClient.post()
                .uri(proofUrl + "/internal/proofs/summary")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userIds", List.of(userId)))
                .retrieve()
                .body(new ParameterizedTypeReference<List<ProofLine>>() {
                });
        return found == null ? List.of() : found;
    }
}

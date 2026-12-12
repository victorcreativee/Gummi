package com.gummi.project.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.*;

/** What team matching needs from other services: who is proven in which careers, and their work. */
@Component
public class MatchClient {

    public record Standing(UUID userId, String career, boolean expert) {
    }

    public record ProofLine(UUID id, UUID userId, String ownerName, String title, String career, String tools, boolean verified) {
    }

    private final RestClient restClient;
    private final String aiUrl;
    private final String proofUrl;

    public MatchClient(RestClient.Builder builder,
                       @Value("${gummi.services.ai-url}") String aiUrl,
                       @Value("${gummi.services.proof-url}") String proofUrl) {
        this.restClient = builder.build();
        this.aiUrl = aiUrl;
        this.proofUrl = proofUrl;
    }

    public List<Standing> professionals(Collection<String> careers) {
        if (careers.isEmpty()) return List.of();
        List<Standing> found = restClient.get()
                .uri(aiUrl + "/internal/professionals?careers={c}", String.join(",", careers))
                .retrieve()
                .body(new ParameterizedTypeReference<List<Standing>>() {
                });
        return found == null ? List.of() : found;
    }

    public List<ProofLine> proofs(Collection<UUID> people) {
        if (people.isEmpty()) return List.of();
        List<ProofLine> found = restClient.post()
                .uri(proofUrl + "/internal/proofs/summary")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userIds", people))
                .retrieve()
                .body(new ParameterizedTypeReference<List<ProofLine>>() {
                });
        return found == null ? List.of() : found;
    }
}

package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.TrustSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Reads trust from the services that own it: proofs and teammate ratings. */
@Component
public class TrustClient {

    private final RestClient restClient;
    private final String proofServiceUrl;
    private final String projectServiceUrl;
    private final String aiServiceUrl;

    public TrustClient(
            RestClient.Builder builder,
            @Value("${gummi.services.proof-url}") String proofServiceUrl,
            @Value("${gummi.services.project-url}") String projectServiceUrl,
            @Value("${gummi.services.ai-url}") String aiServiceUrl
    ) {
        this.restClient = builder.build();
        this.proofServiceUrl = proofServiceUrl;
        this.projectServiceUrl = projectServiceUrl;
        this.aiServiceUrl = aiServiceUrl;
    }

    public record ProofLine(UUID id, UUID userId, String ownerName, String title, String career, String tools,
                            boolean verified) {
    }

    /** People's public proofs, to describe what applicants attached. Best effort: empty if it can't be read. */
    public List<ProofLine> proofsOf(java.util.Collection<UUID> userIds) {
        if (userIds.isEmpty()) return List.of();
        try {
            List<ProofLine> found = restClient.post()
                    .uri(proofServiceUrl + "/internal/proofs/summary")
                    .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                    .body(java.util.Map.of("userIds", userIds))
                    .retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<List<ProofLine>>() {
                    });
            return found == null ? List.of() : found;
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    public TrustSnapshot trustOf(UUID userId) {
        List<Map<String, Object>> proofs = proofsOf(userId);
        int verified = (int) proofs.stream().filter(p -> "VERIFIED".equals(p.get("reviewStatus"))).count();

        Map<?, ?> reputation = restClient.get()
                .uri(projectServiceUrl + "/api/projects/reputation/{id}", userId)
                .retrieve()
                .body(Map.class);
        Object overall = reputation == null ? null : reputation.get("overall");
        Object ratings = reputation == null ? null : reputation.get("ratingCount");

        return new TrustSnapshot(
                verified,
                overall instanceof Number n ? n.doubleValue() : null,
                ratings instanceof Number n ? n.intValue() : 0
        );
    }

    /** Access depends on this, so when it can't be checked the action is refused, not let through. */
    public List<String> professionalCareersOf(UUID userId) {
        try {
            List<?> careers = restClient.get()
                    .uri(aiServiceUrl + "/api/ai/professional/{id}", userId)
                    .retrieve()
                    .body(List.class);
            return careers == null ? List.of() : careers.stream().map(String::valueOf).toList();
        } catch (RestClientException e) {
            throw new NotAllowedException("We couldn't check your Professional status just now. Try again in a moment.");
        }
    }

    public Set<UUID> proofIdsOf(UUID userId) {
        return proofsOf(userId).stream()
                .map(p -> UUID.fromString(String.valueOf(p.get("id"))))
                .collect(Collectors.toSet());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> proofsOf(UUID userId) {
        List<Map<String, Object>> proofs = restClient.get()
                .uri(proofServiceUrl + "/api/proofs/user/{id}", userId)
                .retrieve()
                .body(List.class);
        return proofs == null ? List.of() : proofs;
    }
}

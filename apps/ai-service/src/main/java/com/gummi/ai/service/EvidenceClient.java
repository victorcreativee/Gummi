package com.gummi.ai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Reads someone's claimed skills, shared proofs and the reviews those proofs received. */
@Component
public class EvidenceClient {

    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;
    private final String proofServiceUrl;
    private final String talentServiceUrl;

    public EvidenceClient(
            RestClient.Builder builder,
            @Value("${gummi.services.proof-url}") String proofServiceUrl,
            @Value("${gummi.services.talent-url}") String talentServiceUrl
    ) {
        this.restClient = builder.build();
        this.proofServiceUrl = proofServiceUrl;
        this.talentServiceUrl = talentServiceUrl;
    }

    public List<String> skills(UUID userId) {
        return get(talentServiceUrl + "/api/talent/skills/{id}", userId).stream()
                .map(skill -> String.valueOf(skill.get("skillName")))
                .toList();
    }

    public List<Map<String, Object>> proofs(UUID userId) {
        return get(proofServiceUrl + "/api/proofs/user/{id}", userId);
    }

    public List<Map<String, Object>> reviews(Object proofId) {
        return get(proofServiceUrl + "/api/proofs/{id}/reviews", proofId);
    }

    private List<Map<String, Object>> get(String url, Object id) {
        return restClient.get().uri(url, id).retrieve().body(LIST);
    }
}

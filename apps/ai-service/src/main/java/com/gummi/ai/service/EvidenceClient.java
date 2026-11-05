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
    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;
    private final String proofServiceUrl;
    private final String talentServiceUrl;
    private final String userServiceUrl;
    private final String projectServiceUrl;
    private final String authServiceUrl;

    public EvidenceClient(
            RestClient.Builder builder,
            @Value("${gummi.services.proof-url}") String proofServiceUrl,
            @Value("${gummi.services.talent-url}") String talentServiceUrl,
            @Value("${gummi.services.user-url}") String userServiceUrl,
            @Value("${gummi.services.project-url}") String projectServiceUrl,
            @Value("${gummi.services.auth-url}") String authServiceUrl
    ) {
        this.restClient = builder.build();
        this.proofServiceUrl = proofServiceUrl;
        this.talentServiceUrl = talentServiceUrl;
        this.userServiceUrl = userServiceUrl;
        this.projectServiceUrl = projectServiceUrl;
        this.authServiceUrl = authServiceUrl;
    }

    public List<String> skills(UUID userId) {
        return get(talentServiceUrl + "/api/talent/skills/{id}", userId).stream()
                .map(skill -> String.valueOf(skill.get("skillName")))
                .toList();
    }

    public List<Map<String, Object>> proofs(UUID userId) {
        return get(proofServiceUrl + "/api/proofs/user/{id}", userId);
    }

    /** The career on someone's profile, or null if they haven't set one. */
    public String career(UUID userId) {
        Map<?, ?> profile = restClient.get().uri(userServiceUrl + "/api/users/profiles/{id}", userId).retrieve().body(Map.class);
        Object career = profile == null ? null : profile.get("careerCategory");
        return career == null ? null : career.toString();
    }

    /** Teammate ratings, from the service that owns them. */
    public Map<String, Object> reputation(UUID userId) {
        Map<String, Object> reputation = restClient.get().uri(projectServiceUrl + "/api/projects/reputation/{id}", userId).retrieve().body(MAP);
        return reputation == null ? Map.of() : reputation;
    }

    /** Changes the role and returns a fresh login, since the old token still says Member. */
    public Map<String, Object> promoteToExpert(UUID userId) {
        return restClient.post().uri(authServiceUrl + "/internal/experts/{id}", userId).retrieve().body(MAP);
    }

    public List<Map<String, Object>> reviews(Object proofId) {
        return get(proofServiceUrl + "/api/proofs/{id}/reviews", proofId);
    }

    private List<Map<String, Object>> get(String url, Object id) {
        return restClient.get().uri(url, id).retrieve().body(LIST);
    }
}

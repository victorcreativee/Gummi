package com.gummi.learning.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;

/** Asks the AI service, which owns the decision, what someone is a Professional in. */
@Component
public class ProfessionalClient {

    private final RestClient restClient;
    private final String aiServiceUrl;

    public ProfessionalClient(RestClient.Builder builder, @Value("${gummi.services.ai-url}") String aiServiceUrl) {
        this.restClient = builder.build();
        this.aiServiceUrl = aiServiceUrl;
    }

    /** Access depends on this, so when it can't be checked the action is refused, not let through. */
    public List<String> careersOf(UUID userId) {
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
}

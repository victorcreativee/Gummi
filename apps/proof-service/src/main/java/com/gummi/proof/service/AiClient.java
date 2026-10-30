package com.gummi.proof.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.UUID;

/** Asks the AI service for a first read of a new proof. Best effort: a proof never waits on it. */
@Component
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final RestClient restClient;
    private final String aiServiceUrl;

    public AiClient(RestClient.Builder builder, @Value("${gummi.services.ai-url}") String aiServiceUrl) {
        this.restClient = builder.build();
        this.aiServiceUrl = aiServiceUrl;
    }

    /** {@code refresh} asks for a new read after an edit, replacing any earlier one. */
    public void requestFirstRead(UUID proofId, boolean refresh) {
        try {
            restClient.post()
                    .uri(aiServiceUrl + "/api/ai/assessments/{id}?refresh={refresh}", proofId, refresh)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Could not request a first read for proof {}: {}", proofId, e.getMessage());
        }
    }
}

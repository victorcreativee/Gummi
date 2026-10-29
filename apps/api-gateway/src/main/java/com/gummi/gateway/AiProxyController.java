package com.gummi.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Read-only: first reads are requested service to service, when a proof is created. */
@RestController
@RequestMapping("/api/ai")
public class AiProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.ai-url}")
    private String aiServiceUrl;

    public AiProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping("/assessments/{proofId}")
    public ResponseEntity<Map> getAssessment(@PathVariable String proofId) {
        Map assessment = restClient.get()
                .uri(aiServiceUrl + "/api/ai/assessments/{id}", proofId)
                .retrieve()
                .body(Map.class);
        return assessment == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(assessment);
    }
}

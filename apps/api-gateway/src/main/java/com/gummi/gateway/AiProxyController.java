package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** First reads are requested service to service; people can read them and ask for a skill evaluation. */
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

    /** Public: it only restates public skills, proofs and reviews. */
    @GetMapping("/skills/{userId}")
    public Map getSkillReport(@PathVariable String userId) {
        return restClient.get()
                .uri(aiServiceUrl + "/api/ai/skills/{id}", userId)
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/skills/evaluation/mine")
    public Map mySkillEvaluation(HttpServletRequest request) {
        return post("/api/ai/skills/evaluation/mine", request);
    }

    @PostMapping("/skills/evaluation")
    public Map requestSkillEvaluation(HttpServletRequest request) {
        return post("/api/ai/skills/evaluation", request);
    }

    /** The person is whoever the token says: nobody can read or spend on someone else's evaluation. */
    private Map post(String path, HttpServletRequest request) {
        return restClient.post()
                .uri(aiServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userId", AuthenticatedUser.from(request).userId()))
                .retrieve()
                .body(Map.class);
    }
}

package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Challenges live in the proof service, since every submission is a proof. */
@RestController
@RequestMapping("/api/challenges")
public class ChallengeProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.proof-url}")
    private String proofServiceUrl;

    public ChallengeProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping
    public List getChallenges(@RequestParam(required = false) String category) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/challenges" + (category == null ? "" : "?category={category}"),
                        category == null ? new Object[0] : new Object[]{category})
                .retrieve()
                .body(List.class);
    }

    /** The creator is whoever the token says, whatever the body claims. */
    @PostMapping
    public Map createChallenge(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser creator = AuthenticatedUser.from(request);
        body.put("creatorId", creator.userId());
        body.put("creatorRole", creator.role());
        body.put("creatorName", creator.name());

        return restClient.post()
                .uri(proofServiceUrl + "/api/challenges")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/{challengeId}")
    public Map getChallenge(@PathVariable String challengeId) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/challenges/{id}", challengeId)
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/{challengeId}/submissions")
    public List getSubmissions(@PathVariable String challengeId) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/challenges/{id}/submissions", challengeId)
                .retrieve()
                .body(List.class);
    }
}

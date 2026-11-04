package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/learn")
public class LearnProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.learning-url}")
    private String learningServiceUrl;

    public LearnProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping("/sessions")
    public List getSessions(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String hostId
    ) {
        String uri = UriComponentsBuilder.fromUriString(learningServiceUrl + "/api/learn/sessions")
                .queryParamIfPresent("category", java.util.Optional.ofNullable(category))
                .queryParamIfPresent("hostId", java.util.Optional.ofNullable(hostId))
                .encode()
                .toUriString();
        return restClient.get().uri(uri).retrieve().body(List.class);
    }

    @PostMapping("/sessions")
    public Map createSession(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/learn/sessions", body, request);
    }

    @GetMapping("/sessions/{sessionId}")
    public Map getSession(@PathVariable String sessionId) {
        return restClient.get()
                .uri(learningServiceUrl + "/api/learn/sessions/{id}", sessionId)
                .retrieve()
                .body(Map.class);
    }

    @PutMapping("/sessions/{sessionId}")
    public Map updateSession(@PathVariable String sessionId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        body.put("actorId", actor.userId());
        body.put("actorName", actor.name());
        body.put("actorRole", actor.role());
        return restClient.put()
                .uri(learningServiceUrl + "/api/learn/sessions/{id}", sessionId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/sessions/{sessionId}/seats")
    public List getSeats(@PathVariable String sessionId) {
        return restClient.get()
                .uri(learningServiceUrl + "/api/learn/sessions/{id}/seats", sessionId)
                .retrieve()
                .body(List.class);
    }

    @GetMapping("/user/{userId}")
    public List getUserSessions(@PathVariable String userId) {
        return restClient.get()
                .uri(learningServiceUrl + "/api/learn/user/{id}", userId)
                .retrieve()
                .body(List.class);
    }

    @PostMapping("/sessions/{sessionId}/seats")
    public Map reserveSeat(@PathVariable String sessionId, HttpServletRequest request) {
        return post("/api/learn/sessions/" + sessionId + "/seats", new HashMap<>(), request);
    }

    @PostMapping("/sessions/{sessionId}/seats/release")
    public Map releaseSeat(@PathVariable String sessionId, HttpServletRequest request) {
        return post("/api/learn/sessions/" + sessionId + "/seats/release", new HashMap<>(), request);
    }

    @PostMapping("/sessions/{sessionId}/access")
    public Map getAccess(@PathVariable String sessionId, HttpServletRequest request) {
        return post("/api/learn/sessions/" + sessionId + "/access", new HashMap<>(), request);
    }

    @PostMapping("/sessions/{sessionId}/cancel")
    public Map cancelSession(@PathVariable String sessionId, HttpServletRequest request) {
        return post("/api/learn/sessions/" + sessionId + "/cancel", new HashMap<>(), request);
    }

    /** The actor is whoever the token says, whatever the body claims. */
    private Map post(String path, Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        body.put("actorId", actor.userId());
        body.put("actorName", actor.name());
        body.put("actorRole", actor.role());

        return restClient.post()
                .uri(learningServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }
}

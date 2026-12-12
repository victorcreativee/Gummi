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

    // ---- Learning paths ----

    @GetMapping("/paths")
    public List getPaths(@RequestParam(required = false) String career) {
        String uri = UriComponentsBuilder.fromUriString(learningServiceUrl + "/api/learn/paths")
                .queryParamIfPresent("career", java.util.Optional.ofNullable(career))
                .encode()
                .toUriString();
        return restClient.get().uri(uri).retrieve().body(List.class);
    }

    @GetMapping("/paths/{pathId}")
    public Map getPath(@PathVariable String pathId) {
        return restClient.get().uri(learningServiceUrl + "/api/learn/paths/{id}", pathId).retrieve().body(Map.class);
    }

    @PostMapping("/paths")
    public Map createPath(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/learn/paths", body, request);
    }

    @PutMapping("/paths/{pathId}")
    public Map updatePath(@PathVariable String pathId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        body.put("actorId", actor.userId());
        body.put("actorName", actor.name());
        body.put("actorRole", actor.role());
        return restClient.put()
                .uri(learningServiceUrl + "/api/learn/paths/{id}", pathId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    /** Private: the caller's paths, suggestions, and paths they made. */
    @PostMapping("/paths/mine")
    public Map myPaths(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        return post("/api/learn/paths/mine", body == null ? new HashMap<>() : new HashMap<>(body), request);
    }

    @PostMapping({"/paths/{pathId}/progress", "/paths/{pathId}/follow", "/paths/{pathId}/unfollow"})
    public Map pathAction(@PathVariable String pathId, HttpServletRequest request) {
        String action = request.getRequestURI().substring(request.getRequestURI().lastIndexOf('/') + 1);
        return post("/api/learn/paths/" + pathId + "/" + action, new HashMap<>(), request);
    }

    @PostMapping("/paths/{pathId}/publish")
    public Map publishPath(@PathVariable String pathId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/learn/paths/" + pathId + "/publish", new HashMap<>(body), request);
    }

    @PostMapping("/paths/{pathId}/steps/{stepId}/proof")
    public Map linkProof(@PathVariable String pathId, @PathVariable String stepId, @RequestBody Map<String, Object> body,
                         HttpServletRequest request) {
        return post("/api/learn/paths/" + pathId + "/steps/" + stepId + "/proof", new HashMap<>(body), request);
    }

    // ---- Mentoring ----

    @GetMapping("/mentors")
    public List getMentors(@RequestParam(required = false) String career) {
        String uri = UriComponentsBuilder.fromUriString(learningServiceUrl + "/api/learn/mentors")
                .queryParamIfPresent("career", java.util.Optional.ofNullable(career))
                .encode()
                .toUriString();
        return restClient.get().uri(uri).retrieve().body(List.class);
    }

    @GetMapping("/mentors/{offerId}")
    public Map getMentor(@PathVariable String offerId) {
        return restClient.get().uri(learningServiceUrl + "/api/learn/mentors/{id}", offerId).retrieve().body(Map.class);
    }

    @PostMapping("/mentors")
    public Map saveMentorOffer(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/learn/mentors", new HashMap<>(body), request);
    }

    @PostMapping("/mentors/{offerId}/ask")
    public Map askMentor(@PathVariable String offerId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/learn/mentors/" + offerId + "/ask", new HashMap<>(body), request);
    }

    /** Private: the caller's mentoring, from both sides. */
    @PostMapping("/mentoring/mine")
    public Map myMentoring(HttpServletRequest request) {
        return post("/api/learn/mentoring/mine", new HashMap<>(), request);
    }

    @PostMapping("/mentoring/{id}")
    public Map mentorship(@PathVariable String id, HttpServletRequest request) {
        return post("/api/learn/mentoring/" + id, new HashMap<>(), request);
    }

    @PostMapping({"/mentoring/{id}/answer", "/mentoring/{id}/withdraw", "/mentoring/{id}/checkins", "/mentoring/{id}/end"})
    public Map mentorshipAction(@PathVariable String id, @RequestBody(required = false) Map<String, Object> body,
                                HttpServletRequest request) {
        String action = request.getRequestURI().substring(request.getRequestURI().lastIndexOf('/') + 1);
        return post("/api/learn/mentoring/" + id + "/" + action, body == null ? new HashMap<>() : new HashMap<>(body), request);
    }

    // ---- After a session: ratings, the host's follow-up, the teaching record ----

    @PostMapping({"/sessions/{sessionId}/after", "/sessions/{sessionId}/feedback", "/sessions/{sessionId}/follow-up"})
    public Map afterSession(@PathVariable String sessionId, @RequestBody(required = false) Map<String, Object> body,
                            HttpServletRequest request) {
        String action = request.getRequestURI().substring(request.getRequestURI().lastIndexOf('/') + 1);
        return post("/api/learn/sessions/" + sessionId + "/" + action, body == null ? new HashMap<>() : new HashMap<>(body), request);
    }

    @GetMapping("/hosts/{hostId}/record")
    public Map teachingRecord(@PathVariable String hostId) {
        return restClient.get().uri(learningServiceUrl + "/api/learn/hosts/{id}/record", hostId).retrieve().body(Map.class);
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

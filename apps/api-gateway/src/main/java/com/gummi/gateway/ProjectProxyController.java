package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
public class ProjectProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.project-url}")
    private String projectServiceUrl;

    public ProjectProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping
    public List getProjects(@RequestParam(required = false) String status) {
        return restClient.get()
                .uri(projectServiceUrl + "/api/projects" + (status == null ? "" : "?status={status}"),
                        status == null ? new Object[0] : new Object[]{status})
                .retrieve()
                .body(List.class);
    }

    @PostMapping
    public Map createProject(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/projects", body, request);
    }

    @GetMapping("/user/{userId}")
    public List getUserProjects(@PathVariable String userId) {
        return getList("/api/projects/user/{id}", userId);
    }

    @GetMapping("/reputations")
    public Map getReputations() {
        return restClient.get()
                .uri(projectServiceUrl + "/api/projects/reputations")
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/reputation/{userId}")
    public Map getReputation(@PathVariable String userId) {
        return restClient.get()
                .uri(projectServiceUrl + "/api/projects/reputation/{id}", userId)
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/collaboration/{userId}")
    public Map getCollaboration(@PathVariable String userId) {
        return restClient.get()
                .uri(projectServiceUrl + "/api/projects/collaboration/{id}", userId)
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/{projectId}")
    public Map getProject(@PathVariable String projectId) {
        return restClient.get()
                .uri(projectServiceUrl + "/api/projects/{id}", projectId)
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/{projectId}/members")
    public List getMembers(@PathVariable String projectId) {
        return getList("/api/projects/{id}/members", projectId);
    }

    @GetMapping("/{projectId}/ratings")
    public List getRatingProgress(@PathVariable String projectId) {
        return getList("/api/projects/{id}/ratings", projectId);
    }

    @PostMapping("/{projectId}/requests")
    public Map requestToJoin(@PathVariable String projectId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/projects/" + projectId + "/requests", body, request);
    }

    @PostMapping("/{projectId}/requests/{memberId}/decision")
    public Map decide(
            @PathVariable String projectId,
            @PathVariable String memberId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        return post("/api/projects/" + projectId + "/requests/" + memberId + "/decision", body, request);
    }

    /** Private: teams that need the caller, and invites waiting for them. */
    @PostMapping("/matches")
    public Map matches(HttpServletRequest request) {
        return post("/api/projects/matches", new HashMap<>(), request);
    }

    /** Lead only (the project service checks): proven people who fit the team. */
    @PostMapping("/{projectId}/suggestions")
    public Map suggestions(@PathVariable String projectId, HttpServletRequest request) {
        return post("/api/projects/" + projectId + "/suggestions", new HashMap<>(), request);
    }

    @PostMapping("/{projectId}/invites")
    public Map invite(@PathVariable String projectId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/projects/" + projectId + "/invites", body, request);
    }

    @PostMapping("/{projectId}/invite/answer")
    public Map answerInvite(@PathVariable String projectId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/projects/" + projectId + "/invite/answer", body, request);
    }

    @PostMapping("/{projectId}/status")
    public Map setStatus(@PathVariable String projectId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/projects/" + projectId + "/status", body, request);
    }

    @PostMapping("/{projectId}/ratings")
    public Map rate(@PathVariable String projectId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/projects/" + projectId + "/ratings", body, request);
    }

    @PutMapping("/{projectId}")
    public Map updateProject(@PathVariable String projectId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        stampActor(body, request);
        return restClient.put()
                .uri(projectServiceUrl + "/api/projects/{id}", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    /** The caller's own membership; 204 when they have none. */
    @PostMapping("/{projectId}/membership")
    public ResponseEntity<Map> getMembership(@PathVariable String projectId, HttpServletRequest request) {
        return postForEntity("/api/projects/" + projectId + "/membership", request);
    }

    @PostMapping("/{projectId}/leave")
    public ResponseEntity<Map> leave(@PathVariable String projectId, HttpServletRequest request) {
        return postForEntity("/api/projects/" + projectId + "/leave", request);
    }

    @PostMapping("/{projectId}/members/{memberId}/remove")
    public ResponseEntity<Map> removeMember(
            @PathVariable String projectId,
            @PathVariable String memberId,
            HttpServletRequest request
    ) {
        return postForEntity("/api/projects/" + projectId + "/members/" + memberId + "/remove", request);
    }

    // ---- Team room: private to accepted teammates, so every route is POST ----

    @PostMapping({"/{projectId}/room", "/{projectId}/room/tasks", "/{projectId}/room/tasks/{taskId}",
            "/{projectId}/room/tasks/{taskId}/move", "/{projectId}/room/tasks/{taskId}/remove",
            "/{projectId}/room/updates", "/{projectId}/room/updates/{updateId}/remove"})
    public Map room(@PathVariable String projectId, @RequestBody(required = false) Map<String, Object> body,
                    HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getRequestURI().indexOf("/api/projects/"));
        return post(path, body == null ? new HashMap<>() : new HashMap<>(body), request);
    }

    private ResponseEntity<Map> postForEntity(String path, HttpServletRequest request) {
        Map<String, Object> body = new HashMap<>();
        stampActor(body, request);
        ResponseEntity<Map> response = restClient.post()
                .uri(projectServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(Map.class);
        return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
    }

    /** The actor is whoever the token says, whatever the body claims. */
    private static void stampActor(Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        body.put("actorId", actor.userId());
        body.put("actorName", actor.name());
        body.put("actorRole", actor.role());
    }

    private List getList(String path, String id) {
        return restClient.get()
                .uri(projectServiceUrl + path, id)
                .retrieve()
                .body(List.class);
    }

    private Map post(String path, Map<String, Object> body, HttpServletRequest request) {
        stampActor(body, request);

        return restClient.post()
                .uri(projectServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }
}

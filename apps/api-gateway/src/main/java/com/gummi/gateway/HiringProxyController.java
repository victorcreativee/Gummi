package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

/** Shortlists and invitations from talent search. All private, so all POST. */
@RestController
@RequestMapping("/api/hiring")
public class HiringProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.opportunity-url}")
    private String opportunityServiceUrl;

    public HiringProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @PostMapping("/mine")
    public Map mine(HttpServletRequest request) {
        return post("/api/hiring/mine", null, request);
    }

    @PostMapping("/lists")
    public Map createList(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/hiring/lists", body, request);
    }

    @PostMapping("/lists/{listId}/remove")
    public Map removeList(@PathVariable String listId, HttpServletRequest request) {
        return post("/api/hiring/lists/" + listId + "/remove", null, request);
    }

    @PostMapping("/lists/{listId}/picks")
    public Map savePick(@PathVariable String listId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/hiring/lists/" + listId + "/picks", body, request);
    }

    @PostMapping("/lists/{listId}/picks/remove")
    public Map removePick(@PathVariable String listId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/hiring/lists/" + listId + "/picks/remove", body, request);
    }

    @PostMapping("/invites")
    public Map invite(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/hiring/invites", body, request);
    }

    @PostMapping("/desk")
    public Map desk(HttpServletRequest request) {
        return post("/api/hiring/desk", null, request);
    }

    @PostMapping("/opportunities/{opportunityId}/notes")
    public Map notes(@PathVariable String opportunityId, HttpServletRequest request) {
        return post("/api/hiring/opportunities/" + safe(opportunityId) + "/notes", null, request);
    }

    @PostMapping("/applications/{applicationId}/note")
    public Map saveNote(@PathVariable String applicationId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/hiring/applications/" + safe(applicationId) + "/note", body, request);
    }

    /** Path ids are UUIDs; anything else never reaches the service. */
    private static String safe(String id) {
        try {
            return java.util.UUID.fromString(id).toString();
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
    }

    /** The actor is whoever the token says, whatever the body claims. */
    private Map post(String path, Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> sent = body == null ? new HashMap<>() : new HashMap<>(body);
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        return restClient.post()
                .uri(opportunityServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Map.class);
    }
}

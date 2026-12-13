package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

/** A person's own notifications. Sending them is service-to-service, so it has no route here. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.user-url}")
    private String userServiceUrl;

    public NotificationProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @PostMapping("/feed")
    public Map feed(HttpServletRequest request) {
        return post("/api/notifications/feed", new HashMap<>(), request);
    }

    @PostMapping("/read")
    public Map markRead(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/notifications/read", body, request);
    }

    @PostMapping("/settings")
    public Map settings(HttpServletRequest request) {
        return post("/api/notifications/settings", new HashMap<>(), request);
    }

    @PostMapping("/settings/update")
    public Map updateSettings(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/notifications/settings/update", new HashMap<>(body), request);
    }

    @PostMapping("/settings/community/{communityId}")
    public Map communityMuted(@PathVariable String communityId, HttpServletRequest request) {
        try {
            java.util.UUID.fromString(communityId);
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
        return post("/api/notifications/settings/community/" + communityId, new HashMap<>(), request);
    }

    /** The person is whoever the token says, whatever the body claims. */
    private Map post(String path, Map<String, Object> body, HttpServletRequest request) {
        body.put("userId", AuthenticatedUser.from(request).userId());
        return restClient.post()
                .uri(userServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }
}

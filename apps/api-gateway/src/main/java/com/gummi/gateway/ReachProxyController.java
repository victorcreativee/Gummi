package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

/** Profile and proof views, and each person's own reach. Both need a login. */
@RestController
@RequestMapping("/api/reach")
public class ReachProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.user-url}")
    private String userServiceUrl;

    public ReachProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @PostMapping("/views")
    public ResponseEntity<Void> view(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        Map<String, Object> sent = new HashMap<>();
        sent.put("kind", body.get("kind"));
        sent.put("objectId", body.get("objectId"));
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        restClient.post().uri(userServiceUrl + "/api/reach/views").contentType(MediaType.APPLICATION_JSON)
                .body(sent).retrieve().toBodilessEntity();
        return ResponseEntity.noContent().build();
    }

    /** The caller's own reach, whatever the body says. */
    @PostMapping("/mine")
    public Map mine(HttpServletRequest request) {
        return restClient.post().uri(userServiceUrl + "/api/reach/mine").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userId", AuthenticatedUser.from(request).userId()))
                .retrieve().body(Map.class);
    }
}

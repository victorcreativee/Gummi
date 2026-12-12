package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

/** Anyone signed in can report something. Who reported it comes from the token. */
@RestController
@RequestMapping("/api/reports")
public class ReportProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.user-url}")
    private String userUrl;

    public ReportProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @PostMapping
    public Map report(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        Map<String, Object> sent = new HashMap<>(body);
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        return restClient.post()
                .uri(userUrl + "/api/reports")
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Map.class);
    }
}

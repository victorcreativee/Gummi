package com.gummi.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthProxyController {

    private final RestClient restClient;
    private final EndedSessions ended;

    @Value("${gummi.services.auth-url}")
    private String authServiceUrl;

    public AuthProxyController(RestClient.Builder restClientBuilder, EndedSessions ended) {
        this.restClient = restClientBuilder.build();
        this.ended = ended;
    }

    @GetMapping("/health")
    public Map health() {
        return restClient.get()
                .uri(authServiceUrl + "/api/auth/health")
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/register")
    public Map register(@RequestBody Map<String, Object> body) {
        return restClient.post()
                .uri(authServiceUrl + "/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/login")
    public Map login(@RequestBody Map<String, Object> body) {
        return restClient.post()
                .uri(authServiceUrl + "/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/forgot-password")
    public Map forgotPassword(@RequestBody Map<String, Object> body) {
        return restClient.post()
                .uri(authServiceUrl + "/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/reset-password")
    public Map resetPassword(@RequestBody Map<String, Object> body) {
        Map result = restClient.post()
                .uri(authServiceUrl + "/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
        // A reset ends the old sessions; stop honouring them here straight away.
        ended.refresh();
        return result;
    }

    /** Public directory for Explore: names and roles only. */
    @GetMapping("/people")
    public List getPeople() {
        return restClient.get()
                .uri(authServiceUrl + "/api/auth/people")
                .retrieve()
                .body(List.class);
    }

    @GetMapping("/people/{userId}")
    public Map getPerson(@PathVariable String userId) {
        return restClient.get()
                .uri(authServiceUrl + "/api/auth/people/{id}", userId)
                .retrieve()
                .body(Map.class);
    }
}

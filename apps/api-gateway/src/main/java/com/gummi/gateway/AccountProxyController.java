package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

/**
 * Someone's own account. Unlike /api/auth, these sit behind the token check, and the account is
 * always the token's, whatever the body says.
 */
@RestController
@RequestMapping("/api/account")
public class AccountProxyController {

    private final RestClient restClient;
    private final EndedSessions ended;

    @Value("${gummi.services.auth-url}")
    private String authServiceUrl;

    public AccountProxyController(RestClient.Builder restClientBuilder, EndedSessions ended) {
        this.restClient = restClientBuilder.build();
        this.ended = ended;
    }

    @PostMapping
    public Map me(HttpServletRequest request) {
        return post("/api/account", null, request);
    }

    @PostMapping("/password")
    public Map changePassword(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map result = post("/api/account/password", body, request);
        ended.refresh();
        return result;
    }

    @PostMapping("/sign-out-everywhere")
    public Map signOutEverywhere(HttpServletRequest request) {
        Map result = post("/api/account/sign-out-everywhere", null, request);
        ended.refresh();
        return result;
    }

    private Map post(String path, Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> sent = new HashMap<>();
        if (body != null) {
            sent.put("currentPassword", body.get("currentPassword"));
            sent.put("newPassword", body.get("newPassword"));
        }
        sent.put("userId", AuthenticatedUser.from(request).userId());
        return restClient.post()
                .uri(authServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Map.class);
    }
}

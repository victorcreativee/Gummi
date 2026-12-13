package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Someone's own saved list. Always the token's owner, whatever the body says. */
@RestController
@RequestMapping("/api/saved")
public class SavedProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.user-url}")
    private String userServiceUrl;

    public SavedProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @PostMapping
    public List mine(HttpServletRequest request) {
        return restClient.post().uri(userServiceUrl + "/api/saved").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userId", AuthenticatedUser.from(request).userId()))
                .retrieve().body(List.class);
    }

    @PostMapping("/status")
    public Map status(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return item("/api/saved/status", body, request);
    }

    @PostMapping("/save")
    public Map save(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return item("/api/saved/save", body, request);
    }

    @PostMapping("/remove")
    public Map remove(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return item("/api/saved/remove", body, request);
    }

    private Map item(String path, Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> sent = new HashMap<>();
        sent.put("kind", body.get("kind"));
        sent.put("targetId", body.get("targetId"));
        sent.put("title", body.get("title"));
        sent.put("userId", AuthenticatedUser.from(request).userId());
        return restClient.post().uri(userServiceUrl + path).contentType(MediaType.APPLICATION_JSON)
                .body(sent).retrieve().body(Map.class);
    }
}

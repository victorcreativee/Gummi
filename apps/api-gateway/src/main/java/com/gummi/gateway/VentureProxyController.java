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
import java.util.Optional;

/** Ventures live in the project service. Reading is public; everything else acts as the token's owner. */
@RestController
@RequestMapping("/api/ventures")
public class VentureProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.project-url}")
    private String projectServiceUrl;

    public VentureProxyController(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    @GetMapping
    public List list(@RequestParam(required = false) String career,
                     @RequestParam(required = false) String funding,
                     @RequestParam(required = false) String sort) {
        String uri = UriComponentsBuilder.fromUriString(projectServiceUrl + "/api/ventures")
                .queryParamIfPresent("career", Optional.ofNullable(career))
                .queryParamIfPresent("funding", Optional.ofNullable(funding))
                .queryParamIfPresent("sort", Optional.ofNullable(sort))
                .encode()
                .toUriString();
        return restClient.get().uri(uri).retrieve().body(List.class);
    }

    @GetMapping("/{ventureId}")
    public Map get(@PathVariable String ventureId) {
        return restClient.get().uri(projectServiceUrl + "/api/ventures/{id}", ventureId).retrieve().body(Map.class);
    }

    @PostMapping
    public Map launch(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return send("POST", "/api/ventures", body, request, Map.class);
    }

    @PutMapping("/{ventureId}")
    public Map update(@PathVariable String ventureId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return send("PUT", "/api/ventures/" + ventureId, body, request, Map.class);
    }

    @PostMapping({"/launchable", "/mine", "/watching"})
    public List mineLists(HttpServletRequest request) {
        return send("POST", request.getRequestURI(), new HashMap<>(), request, List.class);
    }

    @PostMapping({"/{ventureId}/private", "/{ventureId}/founders/invite", "/{ventureId}/founders/answer", "/{ventureId}/interest",
            "/{ventureId}/updates", "/{ventureId}/watch", "/{ventureId}/watch/status"})
    public Map action(@PathVariable String ventureId, @RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        return send("POST", request.getRequestURI(), body == null ? new HashMap<>() : body, request, Map.class);
    }

    @GetMapping("/{ventureId}/updates")
    public List updates(@PathVariable String ventureId) {
        return restClient.get().uri(projectServiceUrl + "/api/ventures/{id}/updates", ventureId).retrieve().body(List.class);
    }

    @PostMapping("/{ventureId}/updates/{updateId}/remove")
    public Map removeUpdate(@PathVariable String ventureId, @PathVariable String updateId, HttpServletRequest request) {
        return send("POST", request.getRequestURI(), new HashMap<>(), request, Map.class);
    }

    @PostMapping("/{ventureId}/founders/{userId}/remove")
    public Map remove(@PathVariable String ventureId, @PathVariable String userId, HttpServletRequest request) {
        return send("POST", request.getRequestURI(), new HashMap<>(), request, Map.class);
    }

    /** The actor is whoever the token says, whatever the body claims. */
    private <T> T send(String method, String path, Map<String, Object> body, HttpServletRequest request, Class<T> type) {
        Map<String, Object> sent = new HashMap<>(body);
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        RestClient.RequestBodySpec spec = "PUT".equals(method) ? restClient.put().uri(projectServiceUrl + path) : restClient.post().uri(projectServiceUrl + path);
        return spec.contentType(MediaType.APPLICATION_JSON).body(sent).retrieve().body(type);
    }
}

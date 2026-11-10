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

/** Services live in the opportunity service: it's all work that people earn their way to. */
@RestController
@RequestMapping("/api/services")
public class ServiceProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.opportunity-url}")
    private String opportunityServiceUrl;

    public ServiceProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping
    public List list(@RequestParam(required = false) String career, @RequestParam(required = false) String ownerId) {
        String uri = UriComponentsBuilder.fromUriString(opportunityServiceUrl + "/api/services")
                .queryParamIfPresent("career", Optional.ofNullable(career))
                .queryParamIfPresent("ownerId", Optional.ofNullable(ownerId))
                .encode()
                .toUriString();
        return restClient.get().uri(uri).retrieve().body(List.class);
    }

    @GetMapping("/{serviceId}")
    public Map get(@PathVariable String serviceId) {
        return restClient.get().uri(opportunityServiceUrl + "/api/services/{id}", serviceId).retrieve().body(Map.class);
    }

    @GetMapping("/{serviceId}/reviews")
    public List reviews(@PathVariable String serviceId) {
        return restClient.get().uri(opportunityServiceUrl + "/api/services/{id}/reviews", serviceId).retrieve().body(List.class);
    }

    @PostMapping({"", "/{serviceId}/active", "/{serviceId}/requests", "/requests/mine", "/requests/{requestId}/view",
            "/requests/{requestId}/messages", "/requests/{requestId}/status", "/requests/{requestId}/review"})
    public Map post(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        return restClient.post()
                .uri(opportunityServiceUrl + request.getRequestURI())
                .contentType(MediaType.APPLICATION_JSON)
                .body(withActor(body, request))
                .retrieve()
                .body(Map.class);
    }

    @PutMapping("/{serviceId}")
    public Map update(@PathVariable String serviceId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return restClient.put()
                .uri(opportunityServiceUrl + "/api/services/{id}", serviceId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(withActor(body, request))
                .retrieve()
                .body(Map.class);
    }

    /** The actor is whoever the token says, whatever the body claims. */
    private static Map<String, Object> withActor(Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        Map<String, Object> sent = body == null ? new HashMap<>() : new HashMap<>(body);
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        return sent;
    }
}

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

@RestController
@RequestMapping("/api/opportunities")
public class OpportunityProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.opportunity-url}")
    private String opportunityServiceUrl;

    public OpportunityProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping
    public List getOpportunities(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String posterId
    ) {
        String uri = UriComponentsBuilder.fromUriString(opportunityServiceUrl + "/api/opportunities")
                .queryParamIfPresent("type", Optional.ofNullable(type))
                .queryParamIfPresent("posterId", Optional.ofNullable(posterId))
                .encode()
                .toUriString();
        return restClient.get().uri(uri).retrieve().body(List.class);
    }

    /** Someone's own opportunity alerts. */
    @PostMapping("/alerts")
    public Map alerts(HttpServletRequest request) {
        return post("/api/opportunities/alerts", new HashMap<>(), request, Map.class);
    }

    @PostMapping("/alerts/update")
    public Map updateAlerts(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/opportunities/alerts/update", body, request, Map.class);
    }

    @PostMapping
    public Map createOpportunity(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/opportunities", body, request, Map.class);
    }

    @GetMapping("/trust/{userId}")
    public Map getTrust(@PathVariable String userId) {
        return get("/api/opportunities/trust/{id}", Map.class, userId);
    }

    @GetMapping("/{opportunityId}")
    public Map getOpportunity(@PathVariable String opportunityId) {
        return get("/api/opportunities/{id}", Map.class, opportunityId);
    }

    @GetMapping("/{opportunityId}/eligibility/{userId}")
    public Map getEligibility(@PathVariable String opportunityId, @PathVariable String userId) {
        return get("/api/opportunities/{id}/eligibility/{userId}", Map.class, opportunityId, userId);
    }

    @PostMapping("/{opportunityId}/applications")
    public Map apply(@PathVariable String opportunityId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/opportunities/" + opportunityId + "/applications", body, request, Map.class);
    }

    @PostMapping("/{opportunityId}/applications/list")
    public List getApplications(@PathVariable String opportunityId, HttpServletRequest request) {
        return post("/api/opportunities/" + opportunityId + "/applications/list", new HashMap<>(), request, List.class);
    }

    @PostMapping("/applications/mine")
    public List getMyApplications(HttpServletRequest request) {
        return post("/api/opportunities/applications/mine", new HashMap<>(), request, List.class);
    }

    @PostMapping("/applications/{applicationId}/decision")
    public Map decide(@PathVariable String applicationId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/opportunities/applications/" + applicationId + "/decision", body, request, Map.class);
    }

    @PostMapping("/applications/{applicationId}/interview")
    public Map proposeInterview(@PathVariable String applicationId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/opportunities/applications/" + applicationId + "/interview", body, request, Map.class);
    }

    @PostMapping("/applications/{applicationId}/interview/reply")
    public Map replyToInterview(@PathVariable String applicationId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/opportunities/applications/" + applicationId + "/interview/reply", body, request, Map.class);
    }

    @PostMapping("/applications/{applicationId}/response")
    public Map respond(@PathVariable String applicationId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return post("/api/opportunities/applications/" + applicationId + "/response", body, request, Map.class);
    }

    @PostMapping("/{opportunityId}/close")
    public Map close(@PathVariable String opportunityId, @RequestBody(required = false) Map<String, Object> body,
                     HttpServletRequest request) {
        return post("/api/opportunities/" + opportunityId + "/close", body == null ? new HashMap<>() : new HashMap<>(body), request, Map.class);
    }

    @PutMapping("/{opportunityId}")
    public Map update(@PathVariable String opportunityId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        body.put("actorId", actor.userId());
        body.put("actorName", actor.name());
        body.put("actorRole", actor.role());
        return restClient.put()
                .uri(opportunityServiceUrl + "/api/opportunities/{id}", opportunityId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    private <T> T get(String path, Class<T> type, Object... vars) {
        return restClient.get().uri(opportunityServiceUrl + path, vars).retrieve().body(type);
    }

    /** The actor is whoever the token says, whatever the body claims. */
    private <T> T post(String path, Map<String, Object> body, HttpServletRequest request, Class<T> type) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        body.put("actorId", actor.userId());
        body.put("actorName", actor.name());
        body.put("actorRole", actor.role());

        return restClient.post()
                .uri(opportunityServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(type);
    }
}

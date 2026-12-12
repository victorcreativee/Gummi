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

/** Communities live in the user service. Who is acting always comes from the token. */
@RestController
@RequestMapping("/api/communities")
public class CommunityProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.user-url}")
    private String userServiceUrl;

    public CommunityProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping
    public List list(@RequestParam(required = false) String career) {
        String uri = UriComponentsBuilder.fromUriString(userServiceUrl + "/api/communities")
                .queryParamIfPresent("career", Optional.ofNullable(career)).encode().toUriString();
        return restClient.get().uri(uri).retrieve().body(List.class);
    }

    @GetMapping("/{communityId}")
    public Map get(@PathVariable String communityId) {
        return restClient.get().uri(userServiceUrl + "/api/communities/{id}", communityId).retrieve().body(Map.class);
    }

    @PostMapping({"", "/mine", "/{id}/view", "/{id}/join", "/{id}/leave", "/{id}/requests/approve", "/{id}/requests/decline",
            "/{id}/posts", "/{id}/posts/{postId}/remove", "/{id}/posts/{postId}/pin", "/{id}/posts/{postId}/unpin",
            "/{id}/rules", "/{id}/moderators/add", "/{id}/moderators/remove", "/{id}/members/remove", "/{id}/members/unban"})
    public Object post(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        Map<String, Object> sent = body == null ? new HashMap<>() : new HashMap<>(body);
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        return restClient.post()
                .uri(userServiceUrl + request.getRequestURI())
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Object.class);
    }
}

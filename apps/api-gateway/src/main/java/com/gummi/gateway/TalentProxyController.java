package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/talent")
public class TalentProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.talent-url}")
    private String talentServiceUrl;

    public TalentProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping("/skills/health")
    public Map health() {
        return restClient.get()
                .uri(talentServiceUrl + "/api/talent/skills/health")
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/skills")
    public Map addSkill(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        body.put("userId", AuthenticatedUser.from(request).userId());
        return restClient.post()
                .uri(talentServiceUrl + "/api/talent/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @DeleteMapping("/skills/{skillId}")
    public Map removeSkill(@PathVariable String skillId, HttpServletRequest request) {
        return restClient.delete()
                .uri(talentServiceUrl + "/api/talent/skills/{id}?userId={userId}", skillId,
                        AuthenticatedUser.from(request).userId())
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/skills/{userId}")
    public List getSkills(@PathVariable String userId) {
        return restClient.get()
                .uri(talentServiceUrl + "/api/talent/skills/" + userId)
                .retrieve()
                .body(List.class);
    }

    @GetMapping("/skills")
    public List getAllSkills() {
        return restClient.get()
                .uri(talentServiceUrl + "/api/talent/skills")
                .retrieve()
                .body(List.class);
    }
}

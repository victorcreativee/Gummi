package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** First reads are requested service to service; people can read them and ask for a skill evaluation. */
@RestController
@RequestMapping("/api/ai")
public class AiProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.ai-url}")
    private String aiServiceUrl;

    public AiProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    /** Who is a Professional in which field. Public, like each profile. */
    @GetMapping("/professionals")
    public java.util.List professionals() {
        return restClient.get().uri(aiServiceUrl + "/api/ai/professionals").retrieve().body(java.util.List.class);
    }

    @GetMapping("/professionals/{userId}")
    public java.util.List professionalsOf(@PathVariable String userId) {
        java.util.UUID id;
        try {
            id = java.util.UUID.fromString(userId);
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
        return restClient.get().uri(aiServiceUrl + "/api/ai/professionals/{id}", id).retrieve().body(java.util.List.class);
    }

    @GetMapping("/assessments/{proofId}")
    public ResponseEntity<Map> getAssessment(@PathVariable String proofId) {
        Map assessment = restClient.get()
                .uri(aiServiceUrl + "/api/ai/assessments/{id}", proofId)
                .retrieve()
                .body(Map.class);
        return assessment == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(assessment);
    }

    /** Public: it only restates public skills, proofs and reviews. */
    @GetMapping("/skills/{userId}")
    public Map getSkillReport(@PathVariable String userId) {
        return restClient.get()
                .uri(aiServiceUrl + "/api/ai/skills/{id}", userId)
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/skills/evaluation/mine")
    public Map mySkillEvaluation(HttpServletRequest request) {
        return post("/api/ai/skills/evaluation/mine", request);
    }

    @PostMapping("/skills/evaluation")
    public Map requestSkillEvaluation(HttpServletRequest request) {
        return post("/api/ai/skills/evaluation", request);
    }

    /** Public: who is a Professional in what. */
    @GetMapping("/professional/{userId}")
    public java.util.List<?> getProfessionalCareers(@PathVariable String userId) {
        return restClient.get()
                .uri(aiServiceUrl + "/api/ai/professional/{id}", userId)
                .retrieve()
                .body(java.util.List.class);
    }

    @PostMapping("/professional/mine")
    public Map myProfessionalStanding(HttpServletRequest request) {
        return post("/api/ai/professional/mine", request);
    }

    /** Only the career comes from the client; who is asking comes from the token. */
    @PostMapping("/professional/evaluation")
    public Map requestProfessionalEvaluation(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return restClient.post()
                .uri(aiServiceUrl + "/api/ai/professional/evaluation")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userId", AuthenticatedUser.from(request).userId(), "career", String.valueOf(body.get("career"))))
                .retrieve()
                .body(Map.class);
    }

    /** Steps towards Professional. The client sends its answers; who it is comes from the token. */
    @PostMapping({"/professional/ownership/start", "/professional/ownership/check", "/professional/test/start", "/professional/test/submit"})
    public Map professionalStep(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> sent = new java.util.HashMap<>(body);
        sent.put("userId", AuthenticatedUser.from(request).userId());
        return restClient.post()
                .uri(aiServiceUrl + request.getRequestURI())
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/training/questions")
    public Map addQuestion(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return training("questions", body, request);
    }

    @PostMapping("/training/questions/retire")
    public Map retireQuestion(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return training("questions/retire", body, request);
    }

    @PostMapping("/expert/path")
    public Map expertPath(HttpServletRequest request) {
        return post("/api/ai/expert/path", request);
    }

    /** The role comes from the token, and the rule is checked by the AI service, never here. */
    @PostMapping("/expert/claim")
    public Map claimExpert(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser user = AuthenticatedUser.from(request);
        return restClient.post()
                .uri(aiServiceUrl + "/api/ai/expert/claim")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userId", user.userId(), "role", user.role(), "career", String.valueOf(body.get("career"))))
                .retrieve()
                .body(Map.class);
    }

    @PostMapping("/training/view")
    public Map trainingView(HttpServletRequest request) {
        return training("view", Map.of(), request);
    }

    @PostMapping("/training/label")
    public Map labelTraining(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return training("label", body, request);
    }

    @PostMapping("/training/train")
    public Map trainEvaluator(HttpServletRequest request) {
        return training("train", Map.of(), request);
    }

    /** Who is asking, and whether they're an Expert, come from the token and can't be sent by the client. */
    private Map training(String action, Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser user = AuthenticatedUser.from(request);
        Map<String, Object> sent = new java.util.HashMap<>(body);
        sent.put("userId", user.userId());
        sent.put("role", user.role());
        return restClient.post()
                .uri(aiServiceUrl + "/api/ai/training/" + action)
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Map.class);
    }

    /** The person is whoever the token says: nobody can read or spend on someone else's evaluation. */
    private Map post(String path, HttpServletRequest request) {
        return restClient.post()
                .uri(aiServiceUrl + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("userId", AuthenticatedUser.from(request).userId()))
                .retrieve()
                .body(Map.class);
    }
}

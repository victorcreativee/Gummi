package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/proofs")
public class ProofProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.proof-url}")
    private String proofServiceUrl;

    public ProofProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @GetMapping("/health")
    public Map health() {
        return restClient.get()
                .uri(proofServiceUrl + "/api/proofs/health")
                .retrieve()
                .body(Map.class);
    }

    @PostMapping
    public Map createProof(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser owner = AuthenticatedUser.from(request);
        body.put("userId", owner.userId());
        body.put("userRole", owner.role());
        body.put("ownerName", owner.name());
        return restClient.post()
                .uri(proofServiceUrl + "/api/proofs")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    /** The owner is whoever the token says; the proof service checks it's theirs. */
    @PutMapping("/{proofId}")
    public Map updateProof(@PathVariable String proofId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser owner = AuthenticatedUser.from(request);
        body.put("userId", owner.userId());
        body.put("userRole", owner.role());
        body.put("ownerName", owner.name());
        return restClient.put()
                .uri(proofServiceUrl + "/api/proofs/{id}", proofId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    /** The owner's note on a flagged proof; the proof service checks it's theirs. */
    @PostMapping("/{proofId}/explain")
    public Map explainProof(@PathVariable String proofId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        body.put("userId", AuthenticatedUser.from(request).userId());
        return restClient.post()
                .uri(proofServiceUrl + "/api/proofs/{id}/explain", proofId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }

    @DeleteMapping("/{proofId}")
    public Map deleteProof(@PathVariable String proofId, HttpServletRequest request) {
        return restClient.delete()
                .uri(proofServiceUrl + "/api/proofs/{id}?userId={userId}", proofId,
                        AuthenticatedUser.from(request).userId())
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/explore")
    public List getExploreProofs(@RequestParam(defaultValue = "24") int limit) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/proofs/explore?limit={limit}", limit)
                .retrieve()
                .body(List.class);
    }

    @GetMapping("/stats")
    public List getStats() {
        return restClient.get()
                .uri(proofServiceUrl + "/api/proofs/stats")
                .retrieve()
                .body(List.class);
    }

    @GetMapping("/user/{userId}")
    public List getUserProofs(@PathVariable String userId) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/proofs/user/" + userId)
                .retrieve()
                .body(List.class);
    }
    @GetMapping("/review-queue")
    public List getReviewQueue(@RequestParam String userId, @RequestParam(defaultValue = "5") int limit) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/proofs/review-queue?userId={userId}&limit={limit}", userId, limit)
                .retrieve()
                .body(List.class);
    }

    @GetMapping("/{proofId}")
    public Map getProofById(@PathVariable String proofId) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/proofs/" + proofId)
                .retrieve()
                .body(Map.class);
    }

    @GetMapping("/{proofId}/reviews")
    public List getReviews(@PathVariable String proofId) {
        return restClient.get()
                .uri(proofServiceUrl + "/api/proofs/" + proofId + "/reviews")
                .retrieve()
                .body(List.class);
    }

    /** The reviewer is whoever the token says, whatever the body claims. */
    @PostMapping("/{proofId}/reviews")
    public Map createReview(
            @PathVariable String proofId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        AuthenticatedUser reviewer = AuthenticatedUser.from(request);
        body.put("reviewerId", reviewer.userId());
        body.put("reviewerRole", reviewer.role());
        body.put("reviewerName", reviewer.name());

        return restClient.post()
                .uri(proofServiceUrl + "/api/proofs/" + proofId + "/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);
    }
}
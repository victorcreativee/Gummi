package com.gummi.proof.controller;

import com.gummi.proof.dto.CreateProofRequest;
import com.gummi.proof.dto.CreateReviewRequest;
import com.gummi.proof.dto.ProofStats;
import com.gummi.proof.model.ProofReview;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.service.AiClient;
import com.gummi.proof.service.ProofReviewService;
import com.gummi.proof.service.ProofSubmissionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/proofs")
public class ProofSubmissionController {

    private final ProofSubmissionService proofSubmissionService;
    private final ProofReviewService proofReviewService;
    private final AiClient aiClient;

    public ProofSubmissionController(
            ProofSubmissionService proofSubmissionService,
            ProofReviewService proofReviewService,
            AiClient aiClient
    ) {
        this.proofSubmissionService = proofSubmissionService;
        this.proofReviewService = proofReviewService;
        this.aiClient = aiClient;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "success", true,
                "service", "proof-service",
                "status", "healthy",
                "timestamp", Instant.now().toString()
        );
    }

    @PostMapping
    public ProofSubmission createProof(@Valid @RequestBody CreateProofRequest request) {
        ProofSubmission proof = proofSubmissionService.createProof(request);
        // After the proof is committed, so the AI service can read it.
        aiClient.requestFirstRead(proof.getId(), false);
        return proof;
    }

    /** Per-person proof counts, for Explore. */
    /** Owner only, until the first review. The gateway sets userId from the login. */
    @PutMapping("/{proofId}")
    public ProofSubmission updateProof(@PathVariable UUID proofId, @Valid @RequestBody CreateProofRequest request) {
        ProofSubmission proof = proofSubmissionService.updateProof(proofId, request);
        aiClient.requestFirstRead(proof.getId(), true);
        return proof;
    }

    /** Owner only: their side of it while the proof is flagged. The gateway sets userId from the login. */
    @PostMapping("/{proofId}/explain")
    public ProofSubmission explain(@PathVariable UUID proofId, @RequestBody Map<String, Object> body) {
        Object userId = body.get("userId");
        if (userId == null) throw new com.gummi.proof.service.NotAllowedException("Log in again.");
        return proofSubmissionService.explainDuplicate(proofId, UUID.fromString(userId.toString()), (String) body.get("note"));
    }

    @DeleteMapping("/{proofId}")
    public Map<String, Object> deleteProof(@PathVariable UUID proofId, @RequestParam UUID userId) {
        proofSubmissionService.deleteProof(proofId, userId);
        return Map.of("success", true);
    }

    @GetMapping("/stats")
    public List<ProofStats> getStats() {
        return proofSubmissionService.getStats();
    }

    /** Public, like every proof page. */
    @GetMapping("/explore")
    public List<ProofSubmission> getExploreProofs(@RequestParam(defaultValue = "24") int limit) {
        return proofSubmissionService.getExploreProofs(limit);
    }

    @GetMapping("/user/{userId}")
    public List<ProofSubmission> getUserProofs(@PathVariable UUID userId) {
        return proofSubmissionService.getUserProofs(userId);
    }
    @GetMapping("/review-queue")
    public List<ProofSubmission> getReviewQueue(
            @RequestParam UUID userId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return proofReviewService.getReviewQueue(userId, limit);
    }

    @GetMapping("/{proofId}")
    public ProofSubmission getProofById(@PathVariable UUID proofId) {
        return proofSubmissionService.getProofById(proofId);
    }

    @GetMapping("/{proofId}/reviews")
    public List<ProofReview> getReviews(@PathVariable UUID proofId) {
        return proofReviewService.getReviews(proofId);
    }

    @PostMapping("/{proofId}/reviews")
    public ProofReview createReview(
            @PathVariable UUID proofId,
            @Valid @RequestBody CreateReviewRequest request
    ) {
        return proofReviewService.createReview(proofId, request);
    }
}
package com.gummi.proof.controller;

import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

/**
 * A light summary of several people's public work, for team matching. Service to service only:
 * the gateway has no route here. Removed work and suspected copies are left out.
 */
@RestController
public class ProofSummaryController {

    private final ProofSubmissionRepository proofs;

    public ProofSummaryController(ProofSubmissionRepository proofs) {
        this.proofs = proofs;
    }

    public record ProofLine(UUID id, UUID userId, String ownerName, String title, String career, String tools, boolean verified,
                            UUID challengeId, java.time.Instant createdAt) {
    }

    @PostMapping("/internal/proofs/summary")
    public List<ProofLine> summary(@RequestBody Map<String, List<UUID>> body) {
        List<UUID> people = body.getOrDefault("userIds", List.of());
        if (people.isEmpty()) return List.of();
        if (people.size() > 300) people = people.subList(0, 300);
        return proofs.findByUserIdInAndRemovedFalse(people).stream()
                .filter(p -> p.getDuplicateOfProofId() == null)
                .map(p -> new ProofLine(p.getId(), p.getUserId(), p.getOwnerName(), p.getTitle(),
                        p.getCareerCategory() == null ? null : p.getCareerCategory().name(), p.getToolsUsed(),
                        "VERIFIED".equals(p.getReviewStatus()), p.getChallengeId(), p.getCreatedAt()))
                .toList();
    }
}

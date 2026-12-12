package com.gummi.proof.controller;

import com.gummi.proof.service.ProofSubmissionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Service to service: only the gateway's admin routes reach this, after checking for an admin. */
@RestController
public class ProofAdminController {

    private final ProofSubmissionService proofs;

    public ProofAdminController(ProofSubmissionService proofs) {
        this.proofs = proofs;
    }

    @PostMapping("/internal/admin/proofs/{proofId}/remove")
    public Map<String, Object> removeProof(@PathVariable UUID proofId, @RequestBody(required = false) Map<String, String> body) {
        var proof = proofs.removeProof(proofId, body == null ? null : body.get("reason"));
        return Map.of("success", true, "ownerId", proof.getUserId().toString(), "title", proof.getTitle());
    }

    @PostMapping("/internal/admin/proofs/flagged")
    public List<ProofSubmissionService.Flag> flagged() {
        return proofs.flagged();
    }

    @PostMapping("/internal/admin/proofs/{proofId}/clear-flag")
    public Map<String, Object> clearFlag(@PathVariable UUID proofId) {
        var proof = proofs.clearDuplicate(proofId);
        return Map.of("success", true, "ownerId", proof.getUserId().toString(), "title", proof.getTitle());
    }
}

package com.gummi.proof.controller;

import com.gummi.proof.repository.ProofReviewRepository;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** For the admin pulse only: when things happened, never who. The gateway has no public route to /internal. */
@RestController
public class InternalPulseController {

    private final ProofSubmissionRepository proofs;
    private final ProofReviewRepository reviews;

    public InternalPulseController(ProofSubmissionRepository proofs, ProofReviewRepository reviews) {
        this.proofs = proofs;
        this.reviews = reviews;
    }

    @GetMapping("/internal/pulse")
    public Map<String, List<Instant>> pulse(@RequestParam Instant since) {
        Map<String, List<Instant>> times = new LinkedHashMap<>();
        times.put("proofsShared", proofs.sharedSince(since));
        times.put("reviewsGiven", reviews.givenSince(since));
        times.put("proofsVerified", proofs.verifiedSince(since));
        return times;
    }
}

package com.gummi.proof.controller;

import com.gummi.proof.dto.CreateChallengeRequest;
import com.gummi.proof.model.CareerCategory;
import com.gummi.proof.model.Challenge;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.service.ChallengeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final ChallengeService challengeService;

    public ChallengeController(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @GetMapping
    public List<Challenge> getChallenges(@RequestParam(required = false) CareerCategory category) {
        return challengeService.getChallenges(category);
    }

    @PostMapping
    public Challenge createChallenge(@Valid @RequestBody CreateChallengeRequest request) {
        return challengeService.createChallenge(request);
    }

    @GetMapping("/{challengeId}")
    public Challenge getChallenge(@PathVariable UUID challengeId) {
        return challengeService.getChallenge(challengeId);
    }

    @GetMapping("/{challengeId}/submissions")
    public List<ProofSubmission> getSubmissions(@PathVariable UUID challengeId) {
        return challengeService.getSubmissions(challengeId);
    }
}

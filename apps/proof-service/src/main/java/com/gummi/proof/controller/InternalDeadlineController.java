package com.gummi.proof.controller;

import com.gummi.proof.model.Challenge;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.repository.ChallengeRepository;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** For other services only: the gateway has no route to /internal. */
@RestController
public class InternalDeadlineController {

    private static final int MAX_IDS = 500;

    private final ChallengeRepository challenges;
    private final ProofSubmissionRepository submissions;

    public InternalDeadlineController(ChallengeRepository challenges, ProofSubmissionRepository submissions) {
        this.challenges = challenges;
        this.submissions = submissions;
    }

    public record Deadline(UUID id, String title, boolean open, LocalDate closesOn, Set<UUID> actedIds) {
    }

    /** For deadline reminders: each challenge's last day, and who already submitted to it. */
    @PostMapping("/internal/challenges/deadlines")
    public List<Deadline> deadlines(@RequestBody Map<String, List<UUID>> body) {
        List<UUID> ids = body.getOrDefault("ids", List.of()).stream().filter(Objects::nonNull).distinct().limit(MAX_IDS).toList();
        if (ids.isEmpty()) return List.of();
        List<Deadline> found = new ArrayList<>();
        for (Challenge c : challenges.findAllById(ids)) {
            Set<UUID> submitted = submissions.findByChallengeIdOrderByVerificationScoreDescCreatedAtAsc(c.getId()).stream()
                    .map(ProofSubmission::getUserId).collect(Collectors.toSet());
            found.add(new Deadline(c.getId(), c.getTitle(), c.isOpen(), c.getDeadline(), submitted));
        }
        return found;
    }
}

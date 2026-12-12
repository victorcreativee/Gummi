package com.gummi.proof.service;

import com.gummi.proof.dto.CreateChallengeRequest;
import com.gummi.proof.model.CareerCategory;
import com.gummi.proof.model.Challenge;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.repository.ChallengeRepository;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ChallengeService {

    private static final Set<String> CREATOR_ROLES = Set.of("EXPERT", "ORGANIZATION");
    private static final Set<String> SUBMITTER_ROLES = Set.of("MEMBER", "EXPERT");

    private final ChallengeRepository challengeRepository;
    private final ProofSubmissionRepository proofRepository;

    public ChallengeService(ChallengeRepository challengeRepository, ProofSubmissionRepository proofRepository) {
        this.challengeRepository = challengeRepository;
        this.proofRepository = proofRepository;
    }

    public Challenge createChallenge(CreateChallengeRequest request) {
        if (!CREATOR_ROLES.contains(request.getCreatorRole())) {
            throw new NotAllowedException("Challenges are set by Experts and Organizations.");
        }

        Challenge challenge = new Challenge();
        challenge.setTitle(request.getTitle());
        challenge.setCareerCategory(request.getCareerCategory());
        challenge.setLevel(request.getLevel());
        challenge.setBrief(request.getBrief());
        challenge.setDeliverables(request.getDeliverables());
        challenge.setDeadline(request.getDeadline());
        challenge.setCreatorId(request.getCreatorId());
        challenge.setCreatorName(
                request.getCreatorName() == null || request.getCreatorName().isBlank()
                        ? "GUMMI " + request.getCreatorRole().toLowerCase()
                        : request.getCreatorName().trim()
        );
        challenge.setCreatorRole(request.getCreatorRole());

        return challengeRepository.save(challenge);
    }

    public List<Challenge> getChallenges(CareerCategory category) {
        return category == null
                ? challengeRepository.findAllByOrderByCreatedAtDesc()
                : challengeRepository.findByCareerCategoryOrderByCreatedAtDesc(category);
    }

    public Challenge getChallenge(UUID challengeId) {
        return challengeRepository.findById(challengeId).orElseThrow(ChallengeNotFoundException::new);
    }

    public List<ProofSubmission> getSubmissions(UUID challengeId) {
        getChallenge(challengeId);
        return proofRepository.findByChallengeIdOrderByVerificationScoreDescCreatedAtAsc(challengeId).stream()
                .filter(proof -> !proof.isRemoved())
                .toList();
    }

    /** Checks a proof may answer this challenge and counts it. Call inside the proof's transaction. */
    public Challenge acceptSubmission(UUID challengeId, UUID userId, String userRole) {
        Challenge challenge = getChallenge(challengeId);

        if (!SUBMITTER_ROLES.contains(userRole)) {
            throw new NotAllowedException("Challenges are taken on by Members and Experts.");
        }
        if (challenge.getCreatorId().equals(userId)) {
            throw new NotAllowedException("You can't submit to your own challenge.");
        }
        if (!challenge.isOpen()) {
            throw new NotAllowedException("This challenge has closed.");
        }
        if (proofRepository.existsByChallengeIdAndUserId(challengeId, userId)) {
            throw new NotAllowedException("You've already submitted to this challenge.");
        }

        challenge.recordSubmission();
        return challengeRepository.save(challenge);
    }

    /** A submission was deleted; its seat in the count goes with it. */
    public void releaseSubmission(UUID challengeId) {
        challengeRepository.findById(challengeId).ifPresent(challenge -> {
            challenge.releaseSubmission();
            challengeRepository.save(challenge);
        });
    }
}

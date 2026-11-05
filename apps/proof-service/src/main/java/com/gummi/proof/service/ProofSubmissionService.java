package com.gummi.proof.service;

import com.gummi.proof.dto.CreateProofRequest;
import com.gummi.proof.dto.ProofStats;
import com.gummi.proof.model.Challenge;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.model.ProofType;
import com.gummi.proof.repository.ProofReviewRepository;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProofSubmissionService {

    private static final int MAX_EXPLORE = 60;

    private final ProofSubmissionRepository proofSubmissionRepository;
    private final ProofReviewRepository proofReviewRepository;
    private final ChallengeService challengeService;
    private final Notifier notifier;

    public ProofSubmissionService(
            ProofSubmissionRepository proofSubmissionRepository,
            ProofReviewRepository proofReviewRepository,
            ChallengeService challengeService,
            Notifier notifier
    ) {
        this.proofSubmissionRepository = proofSubmissionRepository;
        this.proofReviewRepository = proofReviewRepository;
        this.challengeService = challengeService;
        this.notifier = notifier;
    }

    @Transactional
    public ProofSubmission createProof(CreateProofRequest request) {
        if (request.getChallengeId() == null && request.getProofType() == ProofType.CHALLENGE_SUBMISSION) {
            throw new NotAllowedException("Challenge submissions are made from the challenge's page.");
        }

        ProofSubmission proof = new ProofSubmission();
        proof.setUserId(request.getUserId());
        proof.setOwnerName(request.getOwnerName());
        proof.setCareerCategory(request.getCareerCategory());
        proof.setProofType(request.getProofType());
        applyContent(proof, request);

        if (request.getChallengeId() != null) {
            Challenge challenge = challengeService.acceptSubmission(
                    request.getChallengeId(), request.getUserId(), request.getUserRole());
            proof.setChallengeId(challenge.getId());
            proof.setCareerCategory(challenge.getCareerCategory());
            proof.setProofType(ProofType.CHALLENGE_SUBMISSION);
            String who = request.getOwnerName() == null || request.getOwnerName().isBlank()
                    ? "Someone" : request.getOwnerName().trim();
            notifier.send(challenge.getCreatorId(), who + " answered your challenge “" + challenge.getTitle() + "”.",
                    "/challenges/" + challenge.getId() + "#submissions");
        }
        proof.touch();
        flagIfDuplicate(proof);
        refreshOwnerName(request);
        return proofSubmissionRepository.save(proof);
    }

    /**
     * Edits are allowed until the first review: reviews judge what was submitted, so the
     * work can't change underneath them. A challenge answer keeps its field and type.
     */
    @Transactional
    public ProofSubmission updateProof(UUID proofId, CreateProofRequest request) {
        ProofSubmission proof = requireOwner(proofId, request.getUserId());
        if (proof.getReviewCount() > 0) {
            throw new NotAllowedException("This proof has been reviewed, so it can't be edited. You can delete it and share a new one.");
        }
        if (proof.getChallengeId() == null) {
            if (request.getProofType() == ProofType.CHALLENGE_SUBMISSION) {
                throw new NotAllowedException("Challenge submissions are made from the challenge's page.");
            }
            proof.setCareerCategory(request.getCareerCategory());
            proof.setProofType(request.getProofType());
        }
        applyContent(proof, request);
        proof.flagDuplicateOf(null, null);
        flagIfDuplicate(proof);
        proof.touch();
        refreshOwnerName(request);
        return proofSubmissionRepository.save(proof);
    }

    /** The owner can always take their work down; its reviews go with it. */
    @Transactional
    public void deleteProof(UUID proofId, UUID userId) {
        ProofSubmission proof = requireOwner(proofId, userId);
        proofReviewRepository.deleteByProofId(proofId);
        if (proof.getChallengeId() != null) {
            challengeService.releaseSubmission(proof.getChallengeId());
        }
        proofSubmissionRepository.delete(proof);
    }

    private void applyContent(ProofSubmission proof, CreateProofRequest request) {
        proof.setTitle(request.getTitle());
        proof.setDescription(request.getDescription());
        proof.setChallenge(blankToNull(request.getChallenge()));
        proof.setProcess(blankToNull(request.getProcess()));
        proof.setOutcome(blankToNull(request.getOutcome()));
        proof.setProofLink(blankToNull(request.getProofLink()));
        proof.setMediaUrl(blankToNull(request.getMediaUrl()));
        proof.setToolsUsed(blankToNull(request.getToolsUsed()));
    }

    private void flagIfDuplicate(ProofSubmission proof) {
        DuplicateCheck.find(proof, proofSubmissionRepository.findAll())
                .ifPresent(match -> proof.flagDuplicateOf(match.proofId(), match.reason()));
    }

    /** Proofs from before names were stored pick up the owner's name the next time they act. */
    private void refreshOwnerName(CreateProofRequest request) {
        if (request.getOwnerName() != null && !request.getOwnerName().isBlank()) {
            proofSubmissionRepository.refreshOwnerName(request.getUserId(), request.getOwnerName().trim());
        }
    }

    private ProofSubmission requireOwner(UUID proofId, UUID userId) {
        ProofSubmission proof = getProofById(proofId);
        if (!proof.getUserId().equals(userId)) {
            throw new NotAllowedException("Only the person who shared this proof can change it.");
        }
        return proof;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public List<ProofStats> getStats() {
        return proofSubmissionRepository.countByUser().stream()
                .map(row -> new ProofStats((UUID) row[0], ((Number) row[1]).longValue(), ((Number) row[2]).longValue()))
                .toList();
    }

    public List<ProofSubmission> getExploreProofs(int limit) {
        return proofSubmissionRepository.findForExplore(PageRequest.of(0, Math.min(Math.max(limit, 1), MAX_EXPLORE)));
    }

    public List<ProofSubmission> getUserProofs(UUID userId) {
        return proofSubmissionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public ProofSubmission getProofById(UUID proofId) {
        return proofSubmissionRepository.findById(proofId)
                .orElseThrow(ProofNotFoundException::new);
    }
}
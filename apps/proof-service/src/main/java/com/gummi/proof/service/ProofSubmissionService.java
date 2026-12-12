package com.gummi.proof.service;

import com.gummi.proof.dto.CreateProofRequest;
import com.gummi.proof.dto.ProofStats;
import com.gummi.proof.model.Challenge;
import com.gummi.proof.model.ProofReview;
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
        boolean flagged = flagIfDuplicate(proof);
        refreshOwnerName(request);
        ProofSubmission saved = proofSubmissionRepository.save(proof);
        if (flagged) tellOwnerFlagged(saved);
        return saved;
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
        boolean flagged = flagIfDuplicate(proof);
        proof.touch();
        refreshOwnerName(request);
        ProofSubmission saved = proofSubmissionRepository.save(proof);
        if (flagged) tellOwnerFlagged(saved);
        return saved;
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

    /** Sets or clears the flag from the current content. True when it's newly flagged against a proof. */
    private boolean flagIfDuplicate(ProofSubmission proof) {
        UUID before = proof.getDuplicateOfProofId();
        var match = DuplicateCheck.find(proof, proofSubmissionRepository.findAll());
        proof.flagDuplicateOf(match.map(DuplicateCheck.Match::proofId).orElse(null), match.map(DuplicateCheck.Match::reason).orElse(null));
        return match.isPresent() && !match.get().proofId().equals(before);
    }

    private void tellOwnerFlagged(ProofSubmission proof) {
        notifier.send(proof.getUserId(), "Your proof “" + proof.getTitle() + "” looks close to another member's. "
                + "Add a note saying how it's yours; it can't be verified until a Gummi admin has compared the two.",
                "/proofs/" + proof.getId());
    }

    // ---- Suspected copies ----

    public record Flag(ProofSubmission proof, ProofSubmission original) {
    }

    /** The owner's side of it: how the work is theirs. Shown to reviewers and to the admin who compares. */
    @Transactional
    public ProofSubmission explainDuplicate(UUID proofId, UUID userId, String note) {
        ProofSubmission proof = requireOwner(proofId, userId);
        if (proof.getDuplicateOfProofId() == null) throw new NotAllowedException("This proof isn't flagged.");
        String text = note == null ? "" : note.trim();
        if (text.length() < 20 || text.length() > 600) {
            throw new NotAllowedException("Explain in 20 to 600 characters: drafts, files or people who can vouch help most.");
        }
        proof.explainDuplicate(text);
        return proofSubmissionRepository.save(proof);
    }

    /** For admins: every proof still flagged, next to the one it looks like, oldest first. */
    public List<Flag> flagged() {
        List<ProofSubmission> list = proofSubmissionRepository.findByDuplicateOfProofIdIsNotNullAndRemovedFalseOrderByCreatedAtAsc();
        java.util.Map<UUID, ProofSubmission> originals = new java.util.HashMap<>();
        proofSubmissionRepository.findAllById(list.stream().map(ProofSubmission::getDuplicateOfProofId).distinct().toList())
                .forEach(p -> originals.put(p.getId(), p));
        return list.stream().map(p -> new Flag(p, originals.get(p.getDuplicateOfProofId()))).toList();
    }

    /** An admin compared the two and it isn't a copy: the flag goes, and reviews already given now count in full. */
    @Transactional
    public ProofSubmission clearDuplicate(UUID proofId) {
        ProofSubmission proof = proofSubmissionRepository.findById(proofId).orElseThrow(ProofNotFoundException::new);
        if (proof.getDuplicateOfProofId() == null) throw new NotAllowedException("This proof isn't flagged.");
        proof.clearDuplicate();
        var reviews = proofReviewRepository.findByProofIdOrderByCreatedAtDesc(proofId);
        if (!reviews.isEmpty()) {
            ProofReview latest = reviews.get(0);
            proof.applyVerdict(VerificationPolicy.evaluate(reviews), reviews.size(), latest.getReviewerId(), latest.getCreatedAt());
        }
        ProofSubmission saved = proofSubmissionRepository.save(proof);
        notifier.send(saved.getUserId(), "A Gummi admin compared your proof “" + saved.getTitle()
                + "” with the other one and found it's your own work. The flag is gone.", "/proofs/" + saved.getId());
        return saved;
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
        return proofSubmissionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(proof -> !proof.isRemoved())
                .toList();
    }

    public ProofSubmission getProofById(UUID proofId) {
        return proofSubmissionRepository.findById(proofId)
                .filter(proof -> !proof.isRemoved())
                .orElseThrow(ProofNotFoundException::new);
    }

    /** Gummi takes down fake or copied work. Its reviews stay, so nothing a reviewer did is lost. */
    public ProofSubmission removeProof(UUID proofId, String reason) {
        ProofSubmission proof = proofSubmissionRepository.findById(proofId).orElseThrow(ProofNotFoundException::new);
        proof.remove(reason == null || reason.isBlank() ? null : reason.trim());
        return proofSubmissionRepository.save(proof);
    }
}
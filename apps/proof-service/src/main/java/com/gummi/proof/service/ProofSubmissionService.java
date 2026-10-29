package com.gummi.proof.service;

import com.gummi.proof.dto.CreateProofRequest;
import com.gummi.proof.dto.ProofStats;
import com.gummi.proof.model.Challenge;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.model.ProofType;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProofSubmissionService {

    private final ProofSubmissionRepository proofSubmissionRepository;
    private final ChallengeService challengeService;

    public ProofSubmissionService(ProofSubmissionRepository proofSubmissionRepository, ChallengeService challengeService) {
        this.proofSubmissionRepository = proofSubmissionRepository;
        this.challengeService = challengeService;
    }

    @Transactional
    public ProofSubmission createProof(CreateProofRequest request) {
        ProofSubmission proof = new ProofSubmission();

        proof.setUserId(request.getUserId());
        proof.setOwnerName(request.getOwnerName());
        proof.setTitle(request.getTitle());
        proof.setCareerCategory(request.getCareerCategory());
        proof.setProofType(request.getProofType());
        proof.setDescription(request.getDescription());
        proof.setChallenge(request.getChallenge());
        proof.setProcess(request.getProcess());
        proof.setOutcome(request.getOutcome());
        proof.setProofLink(request.getProofLink());
        proof.setMediaUrl(request.getMediaUrl());
        proof.setToolsUsed(request.getToolsUsed());

        if (request.getChallengeId() != null) {
            Challenge challenge = challengeService.acceptSubmission(
                    request.getChallengeId(), request.getUserId(), request.getUserRole());
            proof.setChallengeId(challenge.getId());
            proof.setCareerCategory(challenge.getCareerCategory());
            proof.setProofType(ProofType.CHALLENGE_SUBMISSION);
        }
        proof.touch();

        DuplicateCheck.find(proof, proofSubmissionRepository.findAll())
                .ifPresent(match -> proof.flagDuplicateOf(match.proofId(), match.reason()));

        return proofSubmissionRepository.save(proof);
    }

    public List<ProofStats> getStats() {
        return proofSubmissionRepository.countByUser().stream()
                .map(row -> new ProofStats((UUID) row[0], ((Number) row[1]).longValue(), ((Number) row[2]).longValue()))
                .toList();
    }

    public List<ProofSubmission> getUserProofs(UUID userId) {
        return proofSubmissionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
    public ProofSubmission getProofById(UUID proofId) {
        return proofSubmissionRepository.findById(proofId)
                .orElseThrow(ProofNotFoundException::new);
    }
    
}
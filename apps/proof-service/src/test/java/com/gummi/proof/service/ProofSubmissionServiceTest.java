package com.gummi.proof.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.proof.dto.CreateProofRequest;
import com.gummi.proof.model.ProofSubmission;
import com.gummi.proof.repository.ProofReviewRepository;
import com.gummi.proof.repository.ProofSubmissionRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProofSubmissionServiceTest {

    private final UUID ownerId = UUID.randomUUID();
    private final UUID proofId = UUID.randomUUID();
    private final ObjectMapper json = new ObjectMapper();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private ProofSubmissionRepository proofs;
    private ProofReviewRepository reviews;
    private ChallengeService challenges;
    private ProofSubmissionService service;
    private ProofSubmission proof;

    @BeforeEach
    void setUp() {
        proofs = mock(ProofSubmissionRepository.class);
        reviews = mock(ProofReviewRepository.class);
        challenges = mock(ChallengeService.class);
        service = new ProofSubmissionService(proofs, reviews, challenges, mock(Notifier.class));

        proof = new ProofSubmission();
        proof.setUserId(ownerId);
        when(proofs.findById(proofId)).thenReturn(Optional.of(proof));
        when(proofs.findAll()).thenReturn(List.of());
        when(proofs.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private CreateProofRequest request(UUID userId, Map<String, Object> fields) {
        Map<String, Object> body = new java.util.HashMap<>(Map.of(
                "userId", userId.toString(), "title", "Checkout", "careerCategory", "SOFTWARE_ENGINEERING",
                "proofType", "PROJECT", "description", "A checkout."));
        body.putAll(fields);
        return json.convertValue(body, CreateProofRequest.class);
    }

    @Test
    void linksMustBeWebAddressesAndFieldsHaveLimits() {
        assertFalse(validator.validate(request(ownerId, Map.of("proofLink", "javascript:alert(1)"))).isEmpty());
        assertFalse(validator.validate(request(ownerId, Map.of("process", "x".repeat(1601)))).isEmpty());
        assertTrue(validator.validate(request(ownerId, Map.of("proofLink", "https://github.com/me/app"))).isEmpty());
        assertTrue(validator.validate(request(ownerId, Map.of("proofLink", ""))).isEmpty());
    }

    @Test
    void challengeSubmissionsOnlyComeFromAChallenge() {
        assertThrows(NotAllowedException.class,
                () -> service.createProof(request(ownerId, Map.of("proofType", "CHALLENGE_SUBMISSION"))));
    }

    @Test
    void ownerEditsUntilTheFirstReview() {
        ProofSubmission edited = service.updateProof(proofId, request(ownerId, Map.of("title", "New title")));
        assertEquals("New title", edited.getTitle());

        assertThrows(NotAllowedException.class,
                () -> service.updateProof(proofId, request(UUID.randomUUID(), Map.of())));

        proof.applyVerdict(VerificationPolicy.evaluate(List.of()), 1, UUID.randomUUID(), java.time.Instant.now());
        assertThrows(NotAllowedException.class, () -> service.updateProof(proofId, request(ownerId, Map.of())));
    }

    @Test
    void deletingRemovesReviewsAndFreesTheChallengeCount() {
        UUID challengeId = UUID.randomUUID();
        proof.setChallengeId(challengeId);

        assertThrows(NotAllowedException.class, () -> service.deleteProof(proofId, UUID.randomUUID()));
        service.deleteProof(proofId, ownerId);

        verify(reviews).deleteByProofId(proofId);
        verify(challenges).releaseSubmission(challengeId);
        verify(proofs).delete(proof);
    }

    private com.gummi.proof.model.ProofReview review(int score, boolean expert) {
        var r = new com.gummi.proof.model.ProofReview();
        r.setProofId(proofId);
        r.setReviewerId(UUID.randomUUID());
        r.setReviewerRole(expert ? "EXPERT" : "MEMBER");
        r.setQuality(score);
        r.setExecution(score);
        r.setOriginality(score);
        return r;
    }

    @Test
    void aFlaggedProofIsHeldBackFromVerificationUntilAnAdminClearsIt() {
        proof.setTitle("Checkout");
        proof.flagDuplicateOf(UUID.randomUUID(), DuplicateCheck.SAME_LINK);
        var strong = List.of(review(5, true));
        proof.applyVerdict(VerificationPolicy.evaluate(strong), 1, UUID.randomUUID(), java.time.Instant.now());
        assertEquals(VerificationPolicy.IN_REVIEW, proof.getReviewStatus());

        when(reviews.findByProofIdOrderByCreatedAtDesc(proofId)).thenReturn(strong);
        service.clearDuplicate(proofId);
        assertNull(proof.getDuplicateOfProofId());
        assertEquals(VerificationPolicy.VERIFIED, proof.getReviewStatus());
        assertThrows(NotAllowedException.class, () -> service.clearDuplicate(proofId));
    }

    @Test
    void onlyTheOwnerExplainsAndOnlyWhileFlagged() {
        String note = "My drafts from March are in the Figma version history; Aline reviewed them with me.";
        assertThrows(NotAllowedException.class, () -> service.explainDuplicate(proofId, ownerId, note));
        proof.flagDuplicateOf(UUID.randomUUID(), DuplicateCheck.SIMILAR_TEXT);
        assertThrows(RuntimeException.class, () -> service.explainDuplicate(proofId, UUID.randomUUID(), note));
        assertThrows(NotAllowedException.class, () -> service.explainDuplicate(proofId, ownerId, "It's mine"));
        assertEquals(note, service.explainDuplicate(proofId, ownerId, note).getDuplicateNote());
    }
}

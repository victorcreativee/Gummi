package com.gummi.proof.service;

import com.gummi.proof.model.Challenge;
import com.gummi.proof.repository.ChallengeRepository;
import com.gummi.proof.repository.ProofSubmissionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ChallengeServiceTest {

    private final UUID challengeId = UUID.randomUUID();
    private final UUID creatorId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();

    private ChallengeRepository challenges;
    private ProofSubmissionRepository proofs;
    private ChallengeService service;
    private Challenge challenge;

    @BeforeEach
    void setUp() {
        challenges = mock(ChallengeRepository.class);
        proofs = mock(ProofSubmissionRepository.class);
        service = new ChallengeService(challenges, proofs);

        challenge = new Challenge();
        challenge.setCreatorId(creatorId);
        when(challenges.findById(challengeId)).thenReturn(Optional.of(challenge));
        when(challenges.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void memberSubmissionIsCounted() {
        service.acceptSubmission(challengeId, memberId, "MEMBER");
        assertEquals(1, challenge.getSubmissionCount());
    }

    @Test
    void organizationsCannotSubmit() {
        assertThrows(NotAllowedException.class,
                () -> service.acceptSubmission(challengeId, memberId, "ORGANIZATION"));
    }

    @Test
    void creatorCannotSubmitToOwnChallenge() {
        assertThrows(NotAllowedException.class,
                () -> service.acceptSubmission(challengeId, creatorId, "EXPERT"));
    }

    @Test
    void secondSubmissionIsRefused() {
        when(proofs.existsByChallengeIdAndUserId(challengeId, memberId)).thenReturn(true);
        assertThrows(NotAllowedException.class,
                () -> service.acceptSubmission(challengeId, memberId, "MEMBER"));
    }

    @Test
    void challengeStaysOpenThroughItsDeadlineDay() {
        challenge.setDeadline(LocalDate.now());
        assertTrue(challenge.isOpen());

        challenge.setDeadline(LocalDate.now().minusDays(1));
        assertFalse(challenge.isOpen());
        assertThrows(NotAllowedException.class,
                () -> service.acceptSubmission(challengeId, memberId, "MEMBER"));
    }
}

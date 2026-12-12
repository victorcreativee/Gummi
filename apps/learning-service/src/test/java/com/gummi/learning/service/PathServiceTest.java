package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.PathRequest;
import com.gummi.learning.model.*;
import com.gummi.learning.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PathServiceTest {

    private final UUID expert = UUID.randomUUID();
    private final UUID member = UUID.randomUUID();
    private final UUID challenge = UUID.randomUUID();

    private LearningPathRepository paths;
    private PathStepRepository steps;
    private PathFollowRepository follows;
    private ProofClient proofs;
    private PathService service;
    private LearningPath path;

    @BeforeEach
    void setUp() {
        paths = mock(LearningPathRepository.class);
        steps = mock(PathStepRepository.class);
        follows = mock(PathFollowRepository.class);
        proofs = mock(ProofClient.class);
        ChallengeClient challenges = mock(ChallengeClient.class);
        doReturn(null).when(challenges).find(any());
        doReturn(Map.of("id", challenge.toString())).when(challenges).find(challenge);
        service = new PathService(paths, steps, follows, mock(StepEvidenceRepository.class), mock(LearningSessionRepository.class),
                mock(SeatRepository.class), challenges, proofs, mock(ProfessionalClient.class));

        path = new LearningPath(expert, "Esther");
        path.describe("From first frame to client work", "A path for motion designers who want to work with real clients.", CareerCategory.MOTION_DESIGN);
        ReflectionTestUtils.setField(path, "id", UUID.randomUUID());
        when(paths.findById(path.getId())).thenReturn(Optional.of(path));
        when(paths.save(any())).thenAnswer(c -> c.getArgument(0));
        when(steps.countByPath()).thenReturn(List.of());
        when(follows.countByPath()).thenReturn(List.of());
    }

    private PathStep step(StepKind kind) {
        return new PathStep(path.getId(), 0, kind, "A step", null, kind == StepKind.CHALLENGE ? challenge : null,
                kind == StepKind.SESSION ? SessionFormat.LIVE_CRITIQUE : null);
    }

    private PathService.Activity activity(List<ProofClient.ProofLine> work, Set<String> careers, List<LearningSession> attended) {
        return new PathService.Activity(work, careers, attended);
    }

    private ProofClient.ProofLine proof(UUID challengeId, boolean verified) {
        return new ProofClient.ProofLine(UUID.randomUUID(), member, "Ines", "Clinic explainer", "MOTION_DESIGN", null, verified, challengeId, Instant.now());
    }

    @Test
    void aChallengeStepIsDoneOnlyByEnteringThatChallenge() {
        PathStep s = step(StepKind.CHALLENGE);
        assertFalse(PathService.checkOne(path, s, activity(List.of(proof(UUID.randomUUID(), true)), Set.of(), List.of()), null).done());
        var done = PathService.checkOne(path, s, activity(List.of(proof(challenge, true)), Set.of(), List.of()), null);
        assertTrue(done.done());
        assertTrue(done.evidence().startsWith("Entered, and reviewed"));
    }

    @Test
    void aSessionStepNeedsAnAttendedSessionOfThatKindInThisField() {
        PathStep s = step(StepKind.SESSION);
        LearningSession critique = mock(LearningSession.class);
        when(critique.getFormat()).thenReturn(SessionFormat.LIVE_CRITIQUE);
        when(critique.getCareerCategory()).thenReturn(CareerCategory.GRAPHIC_DESIGN);
        when(critique.getId()).thenReturn(UUID.randomUUID());
        when(critique.getTitle()).thenReturn("Critique night");
        assertFalse(PathService.checkOne(path, s, activity(List.of(), Set.of(), List.of(critique)), null).done());
        when(critique.getCareerCategory()).thenReturn(CareerCategory.MOTION_DESIGN);
        assertTrue(PathService.checkOne(path, s, activity(List.of(), Set.of(), List.of(critique)), null).done());
    }

    @Test
    void aProofStepCountsOnlyALinkedProofThatStillExists() {
        PathStep s = step(StepKind.PROOF);
        ProofClient.ProofLine mine = proof(null, false);
        assertFalse(PathService.checkOne(path, s, activity(List.of(mine), Set.of(), List.of()), null).done());
        assertTrue(PathService.checkOne(path, s, activity(List.of(mine), Set.of(), List.of()), mine.id()).done());
        // A removed proof disappears from their work, so the step opens again.
        assertFalse(PathService.checkOne(path, s, activity(List.of(), Set.of(), List.of()), mine.id()).done());
    }

    @Test
    void theProfessionalStepFollowsTheEvaluator() {
        PathStep s = step(StepKind.PROFESSIONAL);
        assertFalse(PathService.checkOne(path, s, activity(List.of(), Set.of("ANIMATION"), List.of()), null).done());
        assertTrue(PathService.checkOne(path, s, activity(List.of(), Set.of("MOTION_DESIGN"), List.of()), null).done());
    }

    @Test
    void onlyExpertsMakePaths() {
        PathRequest request = new PathRequest(member, "Ines", "MEMBER", "My path", "A path written by someone who isn't an Expert yet.",
                CareerCategory.MOTION_DESIGN, List.of(new PathRequest.Step(null, StepKind.PROOF, "Make a thing", null, null, null)));
        assertThrows(NotAllowedException.class, () -> service.create(request));
    }

    @Test
    void aPathNeedsThreeStepsToPublish() {
        when(steps.findByPathIdOrderByPositionAsc(path.getId())).thenReturn(List.of(step(StepKind.PROOF), step(StepKind.PROFESSIONAL)));
        assertThrows(NotAllowedException.class, () -> service.publish(path.getId(), new Actor(expert, "Esther", "EXPERT"), true));
    }

    @Test
    void onlyItsExpertCanChangeAPath() {
        assertThrows(NotAllowedException.class, () -> service.publish(path.getId(), new Actor(UUID.randomUUID(), "Other", "EXPERT"), false));
    }

    @Test
    void draftsCantBeFollowed() {
        assertThrows(NotAllowedException.class, () -> service.follow(path.getId(), new Actor(member, "Ines", "MEMBER")));
    }

    @Test
    void aProofCanOnlyBeLinkedByAFollowerWithTheirOwnWork() {
        PathStep s = step(StepKind.PROOF);
        ReflectionTestUtils.setField(s, "id", UUID.randomUUID());
        when(steps.findById(s.getId())).thenReturn(Optional.of(s));
        Actor ines = new Actor(member, "Ines", "MEMBER");
        assertThrows(NotAllowedException.class, () -> service.linkProof(path.getId(), s.getId(), UUID.randomUUID(), ines));

        when(follows.findByPathIdAndUserId(path.getId(), member)).thenReturn(Optional.of(new PathFollow(path.getId(), member)));
        when(proofs.proofsOf(member)).thenReturn(List.of(proof(null, false)));
        assertThrows(NotAllowedException.class, () -> service.linkProof(path.getId(), s.getId(), UUID.randomUUID(), ines));
    }

    @Test
    void aChallengeStepMustNameARealChallenge() {
        PathRequest request = new PathRequest(expert, "Esther", "EXPERT", "Motion basics", "A path for motion designers who want to work with real clients.",
                CareerCategory.MOTION_DESIGN, List.of(new PathRequest.Step(null, StepKind.CHALLENGE, "Enter the logo sting challenge", null, UUID.randomUUID(), null)));
        assertThrows(NotAllowedException.class, () -> service.create(request));
    }
}

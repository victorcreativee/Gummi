package com.gummi.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ProfessionalDecision;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfessionalEvaluationServiceTest {

    private static final CareerCategory CAREER = CareerCategory.MOTION_DESIGN;

    private final UUID userId = UUID.randomUUID();

    private EvidenceClient evidence;
    private ProfessionalEvaluationRepository evaluations;
    private ProfessionalEvaluationRunner runner;
    private ProfessionalEvaluationService service;

    @BeforeEach
    void setUp() {
        evidence = mock(EvidenceClient.class);
        evaluations = mock(ProfessionalEvaluationRepository.class);
        runner = mock(ProfessionalEvaluationRunner.class);
        service = new ProfessionalEvaluationService(evidence, evaluations, runner,
                mock(com.gummi.ai.repository.CareerModelRepository.class), new ObjectMapper());

        when(evidence.skills(userId)).thenReturn(List.of("After Effects"));
        when(evidence.reviews(any())).thenReturn(List.of());
        when(evaluations.findByUserId(userId)).thenReturn(List.of());
        when(evaluations.findByUserIdAndCareer(userId, CAREER)).thenReturn(Optional.empty());
    }

    private Map<String, Object> proof(String id, String career) {
        Map<String, Object> proof = new HashMap<>();
        proof.put("id", id);
        proof.put("title", "Work " + id);
        proof.put("careerCategory", career);
        return proof;
    }

    private void work(Map<String, Object>... proofs) {
        when(evidence.proofs(userId)).thenReturn(List.of(proofs));
    }

    private ProfessionalEvaluation answered(ProfessionalDecision decision) {
        ProfessionalEvaluation evaluation = new ProfessionalEvaluation(userId, CAREER);
        evaluation.start("old-work");
        evaluation.complete(decision, "{}", "model", 0, "{}");
        when(evaluations.findByUserIdAndCareer(userId, CAREER)).thenReturn(Optional.of(evaluation));
        return evaluation;
    }

    @Test
    void needsTwoPiecesOfWorkInThatCareer() {
        work(proof("1", "MOTION_DESIGN"), proof("2", "ANIMATION"));

        assertThrows(IllegalArgumentException.class, () -> service.request(userId, CAREER));
        verifyNoInteractions(runner);
    }

    @Test
    void suspectedCopiesAreNotEvidence() {
        Map<String, Object> copy = proof("2", "MOTION_DESIGN");
        copy.put("duplicateOfProofId", "someone-elses");
        work(proof("1", "MOTION_DESIGN"), copy);

        assertThrows(IllegalArgumentException.class, () -> service.request(userId, CAREER));
    }

    @Test
    void startsAnEvaluationWhenTheWorkIsThere() {
        work(proof("1", "MOTION_DESIGN"), proof("2", "MOTION_DESIGN"));

        service.request(userId, CAREER);

        verify(runner).run(any(), any(), any(), any());
    }

    @Test
    void aNotYetWaitsAWeek() {
        work(proof("1", "MOTION_DESIGN"), proof("2", "MOTION_DESIGN"));
        answered(ProfessionalDecision.NOT_YET);

        assertThrows(IllegalArgumentException.class, () -> service.request(userId, CAREER));
        verifyNoInteractions(runner);
    }

    @Test
    void aProfessionalIsNeverEvaluatedAgain() {
        work(proof("1", "MOTION_DESIGN"), proof("2", "MOTION_DESIGN"));
        answered(ProfessionalDecision.PROFESSIONAL);

        service.request(userId, CAREER);

        verifyNoInteractions(runner);
    }

    @Test
    void aGoodWriteUpAloneIsNotEnough() {
        ProfessionalEvaluation evaluation = answered(ProfessionalDecision.PROFESSIONAL);
        assertFalse(evaluation.isProfessional());

        evaluation.confirmOwnership();
        assertFalse(evaluation.isProfessional());

        evaluation.passTest();
        assertTrue(evaluation.isProfessional());
    }

    @Test
    void aRevokedCareerStaysClosed() {
        work(proof("1", "MOTION_DESIGN"), proof("2", "MOTION_DESIGN"));
        ProfessionalEvaluation evaluation = answered(ProfessionalDecision.PROFESSIONAL);
        evaluation.confirmOwnership();
        evaluation.passTest();
        evaluation.revoke("The work was someone else's.");

        assertFalse(evaluation.isProfessional());
        evaluation.passTest();
        assertFalse(evaluation.isProfessional());
        assertThrows(IllegalArgumentException.class, () -> service.request(userId, CAREER));
        verifyNoInteractions(runner);
    }

    @Test
    void onlyAPassCountsAsACareer() {
        ProfessionalEvaluation passed = new ProfessionalEvaluation(userId, CareerCategory.ANIMATION);
        passed.start("a");
        passed.complete(ProfessionalDecision.PROFESSIONAL, "{}", "model", 0, "{}");
        passed.confirmOwnership();
        passed.passTest();
        ProfessionalEvaluation notYet = new ProfessionalEvaluation(userId, CAREER);
        notYet.start("b");
        notYet.complete(ProfessionalDecision.NOT_YET, "{}", "model", 0, "{}");
        ProfessionalEvaluation failed = new ProfessionalEvaluation(userId, CareerCategory.FILM_MAKING);
        failed.start("c");
        failed.fail("The AI service returned an error.");
        when(evaluations.findByUserId(userId)).thenReturn(List.of(passed, notYet, failed));

        assertEquals(List.of(CareerCategory.ANIMATION), service.careersOf(userId));
    }
}

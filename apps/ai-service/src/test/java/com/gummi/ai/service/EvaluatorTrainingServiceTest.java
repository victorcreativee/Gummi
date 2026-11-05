package com.gummi.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.dto.TrainingRequest;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ProfessionalDecision;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.repository.CareerModelRepository;
import com.gummi.ai.repository.EvaluatorLabelRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EvaluatorTrainingServiceTest {

    private final UUID expertId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID evaluationId = UUID.randomUUID();

    private EvidenceClient evidence;
    private ProfessionalEvaluationRepository evaluations;
    private EvaluatorLabelRepository labels;
    private CareerModelRepository models;
    private EvaluatorTrainingService service;

    @BeforeEach
    void setUp() {
        evidence = mock(EvidenceClient.class);
        evaluations = mock(ProfessionalEvaluationRepository.class);
        labels = mock(EvaluatorLabelRepository.class);
        models = mock(CareerModelRepository.class);
        com.gummi.ai.repository.ExpertCareerRepository experts = mock(com.gummi.ai.repository.ExpertCareerRepository.class);
        when(experts.findById(any())).thenReturn(Optional.empty());
        service = new EvaluatorTrainingService(evidence, evaluations, labels, models,
                mock(com.gummi.ai.repository.SkillQuestionRepository.class), experts, mock(ProfessionalEvaluationService.class), new ObjectMapper());
        when(evidence.career(expertId)).thenReturn("FILM_MAKING");
        when(models.findById(any())).thenReturn(Optional.empty());
        when(labels.findByCareer(any())).thenReturn(List.of());
    }

    private void evaluationBy(UUID owner, CareerCategory career) {
        ProfessionalEvaluation evaluation = new ProfessionalEvaluation(owner, career);
        evaluation.start("work");
        evaluation.complete(ProfessionalDecision.NOT_YET, "{}", "model", 40, "{\"proofs\":[],\"reviewScore\":0}");
        when(evaluations.findById(evaluationId)).thenReturn(Optional.of(evaluation));
    }

    private TrainingRequest judge(String role) {
        return new TrainingRequest(expertId, role, evaluationId, ProfessionalDecision.PROFESSIONAL, null, null, null, null);
    }

    @Test
    void onlyExpertsTrain() {
        assertThrows(IllegalArgumentException.class, () -> service.view(judge("MEMBER")));
        assertThrows(IllegalArgumentException.class, () -> service.train(judge("ORGANIZATION")));
    }

    @Test
    void anExpertNeedsACareerOnTheirProfile() {
        when(evidence.career(expertId)).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () -> service.view(judge("EXPERT")));
    }

    @Test
    void anExpertOnlyJudgesTheirOwnCareer() {
        evaluationBy(memberId, CareerCategory.ANIMATION);

        assertThrows(IllegalArgumentException.class, () -> service.label(judge("EXPERT")));
        verify(labels, never()).save(any());
    }

    @Test
    void anExpertCantJudgeTheirOwnWork() {
        evaluationBy(expertId, CareerCategory.FILM_MAKING);

        assertThrows(IllegalArgumentException.class, () -> service.label(judge("EXPERT")));
    }

    @Test
    void aDecisionIsSavedOnce() {
        evaluationBy(memberId, CareerCategory.FILM_MAKING);

        service.label(judge("EXPERT"));
        verify(labels).save(any());

        when(labels.existsByEvaluationIdAndExpertId(any(), any())).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.label(judge("EXPERT")));
    }

    @Test
    void trainingWaitsForEnoughDecisions() {
        assertThrows(IllegalArgumentException.class, () -> service.train(judge("EXPERT")));
        verify(models, never()).save(any());
    }
}

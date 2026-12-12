package com.gummi.ai.service;

import com.gummi.ai.dto.EvaluatorOverview;
import com.gummi.ai.dto.TrainingView;
import com.gummi.ai.model.AssessmentStatus;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.CareerModel;
import com.gummi.ai.model.ExpertCareer;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.model.SkillQuestion;
import com.gummi.ai.repository.CareerModelRepository;
import com.gummi.ai.repository.ExpertCareerRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import com.gummi.ai.repository.SkillQuestionRepository;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** What the person running Gummi needs to keep the evaluator honest. */
@Service
public class EvaluatorAdminService {

    private final ProfessionalEvaluationRepository evaluations;
    private final ExpertCareerRepository experts;
    private final SkillQuestionRepository questions;
    private final CareerModelRepository models;

    public EvaluatorAdminService(
            ProfessionalEvaluationRepository evaluations,
            ExpertCareerRepository experts,
            SkillQuestionRepository questions,
            CareerModelRepository models
    ) {
        this.evaluations = evaluations;
        this.experts = experts;
        this.questions = questions;
        this.models = models;
    }

    public EvaluatorOverview overview() {
        Map<CareerCategory, List<ProfessionalEvaluation>> done = evaluations.findByStatus(AssessmentStatus.READY).stream()
                .collect(Collectors.groupingBy(ProfessionalEvaluation::getCareer));
        Map<CareerCategory, Long> expertCounts = experts.findAll().stream()
                .collect(Collectors.groupingBy(ExpertCareer::getCareer, Collectors.counting()));
        List<EvaluatorOverview.CareerStats> careers = Arrays.stream(CareerCategory.values()).map(career -> {
            List<ProfessionalEvaluation> list = done.getOrDefault(career, List.of());
            return new EvaluatorOverview.CareerStats(career, list.size(),
                    (int) list.stream().filter(ProfessionalEvaluation::isWriteUpPassed).count(),
                    (int) list.stream().filter(ProfessionalEvaluation::isProfessional).count(),
                    expertCounts.getOrDefault(career, 0L).intValue(),
                    questions.findByCareerAndRetiredFalse(career).size(),
                    models.findById(career).map(CareerModel::name).orElse(GummiEvaluator.VERSION));
        }).toList();
        List<EvaluatorOverview.Decision> recent = evaluations.findTop100ByStatusOrderByCompletedAtDesc(AssessmentStatus.READY).stream()
                .map(e -> new EvaluatorOverview.Decision(e.getId(), e.getUserId(), e.getCareer(), e.getScore(), e.isWriteUpPassed(),
                        e.isOwnershipVerified(), e.isTestPassed(), e.isProfessional(), e.isRevoked(), e.getModel(), e.getCompletedAt()))
                .toList();
        return new EvaluatorOverview(careers, recent);
    }

    /** Takes back Professional status in one career. Expert status in it goes too. */
    public void revoke(UUID userId, CareerCategory career, String reason) {
        ProfessionalEvaluation evaluation = evaluations.findByUserIdAndCareer(userId, career)
                .orElseThrow(() -> new IllegalArgumentException("This person has no evaluation in that career."));
        evaluation.revoke(reason == null || reason.isBlank() ? null : reason.trim());
        evaluations.save(evaluation);
        experts.findById(userId).filter(e -> e.getCareer() == career).ifPresent(experts::delete);
    }

    public List<TrainingView.Question> questions(CareerCategory career) {
        return questions.findByCareerAndRetiredFalse(career).stream()
                .map(q -> new TrainingView.Question(q.getId(), q.getPrompt(), q.optionList(), q.getAuthorId() == null))
                .toList();
    }

    public void retire(UUID questionId) {
        SkillQuestion question = questions.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("We couldn't find that question."));
        question.retire();
        questions.save(question);
    }
}

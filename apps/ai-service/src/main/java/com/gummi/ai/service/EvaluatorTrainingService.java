package com.gummi.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.dto.TrainingRequest;
import com.gummi.ai.dto.TrainingView;
import com.gummi.ai.model.AssessmentStatus;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.CareerModel;
import com.gummi.ai.model.EvaluatorLabel;
import com.gummi.ai.model.ExpertCareer;
import com.gummi.ai.model.ProfessionalDecision;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.model.SkillQuestion;
import com.gummi.ai.repository.CareerModelRepository;
import com.gummi.ai.repository.EvaluatorLabelRepository;
import com.gummi.ai.repository.ExpertCareerRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import com.gummi.ai.repository.SkillQuestionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Experts teach the evaluator their own career: they judge real work, then train on those decisions. */
@Service
public class EvaluatorTrainingService {

    private static final int QUEUE_SIZE = 5;
    private static final List<String> SHOWN = List.of("title", "description", "challenge", "process", "outcome", "toolsUsed", "proofLink");

    private final EvidenceClient evidence;
    private final ProfessionalEvaluationRepository evaluations;
    private final EvaluatorLabelRepository labels;
    private final CareerModelRepository models;
    private final SkillQuestionRepository questions;
    private final ExpertCareerRepository experts;
    private final ProfessionalEvaluationService professional;
    private final ObjectMapper json;

    public EvaluatorTrainingService(
            EvidenceClient evidence,
            ProfessionalEvaluationRepository evaluations,
            EvaluatorLabelRepository labels,
            CareerModelRepository models,
            SkillQuestionRepository questions,
            ExpertCareerRepository experts,
            ProfessionalEvaluationService professional,
            ObjectMapper json
    ) {
        this.evidence = evidence;
        this.evaluations = evaluations;
        this.labels = labels;
        this.models = models;
        this.questions = questions;
        this.experts = experts;
        this.professional = professional;
        this.json = json;
    }

    public TrainingView view(TrainingRequest request) {
        return view(request.userId(), expertCareer(request), null);
    }

    public TrainingView label(TrainingRequest request) {
        CareerCategory career = expertCareer(request);
        if (request.evaluationId() == null || request.decision() == null) {
            throw new IllegalArgumentException("Choose a decision first.");
        }
        ProfessionalEvaluation evaluation = evaluations.findById(request.evaluationId())
                .orElseThrow(() -> new IllegalArgumentException("We couldn't find that evaluation."));
        if (evaluation.getCareer() != career) {
            throw new IllegalArgumentException("You train the evaluator in your own career.");
        }
        if (evaluation.getUserId().equals(request.userId())) {
            throw new IllegalArgumentException("You can't judge your own work.");
        }
        if (labels.existsByEvaluationIdAndExpertId(evaluation.getId(), request.userId())) {
            throw new IllegalArgumentException("You've already judged this work.");
        }
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        labels.save(new EvaluatorLabel(evaluation.getId(), request.userId(), career, request.decision(),
                evaluation.isWriteUpPassed(), evaluation.getSignals(), note));
        return view(request.userId(), career, null);
    }

    public TrainingView train(TrainingRequest request) {
        CareerCategory career = expertCareer(request);
        List<CareerTrainer.Example> examples = labels.findByCareer(career).stream().map(this::example).toList();
        if (!CareerTrainer.enough(examples)) {
            throw new IllegalArgumentException("Judge " + CareerTrainer.EXAMPLES_NEEDED + " pieces of work, with at least "
                    + CareerTrainer.EACH_KIND_NEEDED + " of each decision, before training.");
        }

        double accuracy = CareerTrainer.accuracy(examples);
        double current = CareerTrainer.currentAccuracy(examples);
        // A model only replaces the standard in use if it does better on work it has never seen.
        if (accuracy < CareerTrainer.LEAST_ACCURACY || accuracy < current) {
            return view(request.userId(), career, "This training reached " + percent(accuracy) + " accuracy, against "
                    + percent(current) + " for the evaluator as it stands, so nothing changed. Judge more work and train again.");
        }
        CareerTrainer.Model learned = CareerTrainer.fit(examples);
        CareerModel model = models.findById(career).orElseGet(() -> new CareerModel(career));
        model.learn(learned.weights(), learned.bias(), examples.size(), accuracy, request.userId());
        models.save(model);
        return view(request.userId(), career, "The evaluator now uses this standard for " + career.label() + ": "
                + percent(accuracy) + " accuracy on work it hadn't seen.");
    }

    /** The correct answer first, then at least two wrong ones. */
    public TrainingView addQuestion(TrainingRequest request) {
        CareerCategory career = expertCareer(request);
        List<String> answers = request.answers() == null ? List.of() : request.answers().stream()
                .filter(a -> a != null && !a.isBlank()).map(a -> a.replace('\n', ' ').trim()).toList();
        if (request.prompt() == null || request.prompt().isBlank() || answers.size() < 3) {
            throw new IllegalArgumentException("Write the question, the correct answer and at least two wrong ones.");
        }
        questions.save(new SkillQuestion(career, request.prompt().trim(), answers, request.userId()));
        return view(request.userId(), career, null);
    }

    public TrainingView retireQuestion(TrainingRequest request) {
        CareerCategory career = expertCareer(request);
        SkillQuestion question = questions.findById(request.questionId())
                .filter(q -> q.getCareer() == career)
                .orElseThrow(() -> new IllegalArgumentException("We couldn't find that question in your career."));
        question.retire();
        questions.save(question);
        return view(request.userId(), career, null);
    }

    private CareerTrainer.Example example(EvaluatorLabel label) {
        return new CareerTrainer.Example(GummiEvaluator.signalValues(parse(label.getSignals())),
                label.getDecision() == ProfessionalDecision.PROFESSIONAL, label.isEvaluatorPassed());
    }

    private TrainingView view(UUID expertId, CareerCategory career, String message) {
        List<EvaluatorLabel> found = labels.findByCareer(career);
        int yes = (int) found.stream().filter(l -> l.getDecision() == ProfessionalDecision.PROFESSIONAL).count();
        boolean ready = CareerTrainer.enough(found.stream().map(this::example).toList());
        TrainingView.Model model = models.findById(career)
                .map(m -> new TrainingView.Model(m.getVersion(), m.getExamples(), m.getAccuracy(), m.getTrainedAt()))
                .orElse(null);
        List<TrainingView.Item> items = evaluations
                .findToJudge(career, AssessmentStatus.READY, expertId, PageRequest.of(0, QUEUE_SIZE)).stream()
                .map(evaluation -> new TrainingView.Item(evaluation.getId(), professional.workOf(evaluation).stream().map(this::shown).toList()))
                .toList();
        return new TrainingView(career, found.size(), yes, found.size() - yes, CareerTrainer.EXAMPLES_NEEDED,
                CareerTrainer.EACH_KIND_NEEDED, ready, model, message, items,
                questions.findByCareerAndRetiredFalse(career).stream()
                        .map(q -> new TrainingView.Question(q.getId(), q.getPrompt(), q.optionList(), q.getAuthorId() == null))
                        .toList());
    }

    /** Only the work: no name, no reviews and no earlier decision to lean on. */
    private Map<String, Object> shown(Map<String, Object> proof) {
        Map<String, Object> work = new LinkedHashMap<>();
        SHOWN.forEach(field -> work.put(field, proof.get(field)));
        return work;
    }

    private CareerCategory expertCareer(TrainingRequest request) {
        if (!"EXPERT".equals(request.role())) {
            throw new IllegalArgumentException("The evaluator is trained by Experts.");
        }
        Optional<ExpertCareer> earned = experts.findById(request.userId());
        if (earned.isPresent()) return earned.get().getCareer();
        String career = evidence.career(request.userId());
        if (career == null || career.isBlank()) {
            throw new IllegalArgumentException("Add your career to your profile first.");
        }
        return CareerCategory.valueOf(career);
    }

    private Map<String, Object> parse(String signals) {
        try {
            return json.readValue(signals, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("A saved evaluation couldn't be read.", e);
        }
    }

    private static String percent(double value) {
        return Math.round(value * 100) + "%";
    }
}

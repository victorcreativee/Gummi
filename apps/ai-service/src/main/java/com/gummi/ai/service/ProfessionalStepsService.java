package com.gummi.ai.service;

import com.gummi.ai.dto.SkillTestView;
import com.gummi.ai.dto.StepRequest;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.model.SkillQuestion;
import com.gummi.ai.model.SkillTestAttempt;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import com.gummi.ai.repository.SkillQuestionRepository;
import com.gummi.ai.repository.SkillTestAttemptRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.stream.IntStream;

/** The two checks after the write-ups: is the work really yours, and can you really do the job. */
@Service
public class ProfessionalStepsService {

    static final int QUESTIONS_PER_TEST = 8;
    static final int PASS_MARK = 6;
    /** Enough to think on a slow connection, too little to look everything up. */
    static final Duration TIME_ALLOWED = Duration.ofMinutes(8);
    static final Duration WAIT_AFTER_FAILING = Duration.ofDays(7);
    private static final Duration SLOW_NETWORK = Duration.ofSeconds(20);
    private static final String CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    private final ProfessionalEvaluationRepository evaluations;
    private final SkillQuestionRepository questions;
    private final SkillTestAttemptRepository attempts;
    private final ProfessionalEvaluationService professional;
    private final OwnershipChecker checker;
    private final SecureRandom random = new SecureRandom();

    public ProfessionalStepsService(
            ProfessionalEvaluationRepository evaluations,
            SkillQuestionRepository questions,
            SkillTestAttemptRepository attempts,
            ProfessionalEvaluationService professional,
            OwnershipChecker checker
    ) {
        this.evaluations = evaluations;
        this.questions = questions;
        this.attempts = attempts;
        this.professional = professional;
        this.checker = checker;
    }

    /** Picks which piece of work to prove, and issues the code for it. */
    public void startOwnership(StepRequest request) {
        ProfessionalEvaluation evaluation = passedWriteUps(request);
        Map<String, Object> proof = professional.workOf(evaluation).stream()
                .filter(p -> String.valueOf(p.get("id")).equals(request.proofId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Choose one of your own pieces of work."));
        String link = String.valueOf(proof.get("proofLink"));
        if (!OwnershipChecker.canCheck(link)) {
            throw new IllegalArgumentException("We can't read that site yet. Choose work on GitHub, GitLab, YouTube, Vimeo, Behance, "
                    + "Dribbble, ArtStation or Kaggle, or a live site on Vercel, Netlify or GitHub Pages.");
        }
        evaluation.issueOwnershipCode(code(), link);
        evaluations.save(evaluation);
    }

    public void checkOwnership(StepRequest request) {
        ProfessionalEvaluation evaluation = passedWriteUps(request);
        if (evaluation.getOwnershipCode() == null) {
            throw new IllegalArgumentException("Choose a piece of work first.");
        }
        if (!checker.pageContains(evaluation.getOwnershipLink(), evaluation.getOwnershipCode())) {
            throw new IllegalArgumentException("We couldn't find your code on that page. It must be public and visible on "
                    + "the page itself, such as the README or the description.");
        }
        evaluation.confirmOwnership();
        evaluations.save(evaluation);
    }

    public SkillTestView startTest(StepRequest request) {
        ProfessionalEvaluation evaluation = passedWriteUps(request);
        if (!evaluation.isOwnershipVerified()) {
            throw new IllegalArgumentException("Show the work is yours first.");
        }
        if (evaluation.isTestPassed()) {
            throw new IllegalArgumentException("You've already passed this test.");
        }
        Optional<SkillTestAttempt> last = attempts.findFirstByUserIdAndCareerOrderByStartedAtDesc(request.userId(), request.career());
        if (last.isPresent() && last.get().isOpen()) {
            if (last.get().getDeadline().isAfter(Instant.now())) return view(last.get());
            // A sitting that ran out of time counts: closing the tab is not a free second look.
            last.get().finish(0, false);
            attempts.save(last.get());
        }
        requireWaitOver(last);

        List<SkillQuestion> pool = new ArrayList<>(questions.findByCareerAndRetiredFalse(request.career()));
        if (pool.size() < QUESTIONS_PER_TEST) {
            throw new IllegalArgumentException("This career's test isn't ready yet. Experts are adding questions.");
        }
        Collections.shuffle(pool, random);
        List<UUID> chosen = pool.stream().limit(QUESTIONS_PER_TEST).map(SkillQuestion::getId).toList();
        return view(attempts.save(new SkillTestAttempt(request.userId(), request.career(), chosen, random.nextLong(), TIME_ALLOWED)));
    }

    public void submitTest(StepRequest request) {
        ProfessionalEvaluation evaluation = passedWriteUps(request);
        SkillTestAttempt attempt = attempts.findFirstByUserIdAndCareerOrderByStartedAtDesc(request.userId(), request.career())
                .filter(SkillTestAttempt::isOpen)
                .orElseThrow(() -> new IllegalArgumentException("There's no test in progress."));

        boolean inTime = Instant.now().isBefore(attempt.getDeadline().plus(SLOW_NETWORK));
        Map<UUID, Integer> answers = request.answers() == null ? Map.of() : request.answers();
        int correct = !inTime ? 0 : (int) attempt.questions().stream()
                .filter(id -> isCorrect(attempt, id, answers.get(id)))
                .count();
        boolean passed = correct >= PASS_MARK;
        attempt.finish(correct, passed);
        attempts.save(attempt);
        if (passed) {
            evaluation.passTest();
            evaluations.save(evaluation);
        }
    }

    public Instant testTryAgainFrom(UUID userId, CareerCategory career) {
        return attempts.findFirstByUserIdAndCareerOrderByStartedAtDesc(userId, career)
                .filter(a -> !a.isOpen() && !a.isPassed())
                .map(a -> a.getFinishedAt().plus(WAIT_AFTER_FAILING))
                .filter(when -> when.isAfter(Instant.now()))
                .orElse(null);
    }

    private void requireWaitOver(Optional<SkillTestAttempt> last) {
        last.filter(a -> !a.isOpen() && !a.isPassed())
                .map(a -> a.getFinishedAt().plus(WAIT_AFTER_FAILING))
                .filter(when -> when.isAfter(Instant.now()))
                .ifPresent(when -> {
                    throw new IllegalArgumentException("You can take the test again from " + DAY.format(when) + ".");
                });
    }

    private boolean isCorrect(SkillTestAttempt attempt, UUID questionId, Integer shown) {
        if (shown == null) return false;
        SkillQuestion question = questions.findById(questionId).orElse(null);
        if (question == null) return false;
        List<Integer> order = order(attempt, question);
        return shown >= 0 && shown < order.size() && order.get(shown) == 0;
    }

    private SkillTestView view(SkillTestAttempt attempt) {
        List<SkillTestView.Question> shown = attempt.questions().stream()
                .map(id -> questions.findById(id).orElseThrow())
                .map(question -> {
                    List<String> options = question.optionList();
                    return new SkillTestView.Question(question.getId(), question.getPrompt(),
                            order(attempt, question).stream().map(options::get).toList());
                })
                .toList();
        return new SkillTestView(attempt.getDeadline(), PASS_MARK, shown);
    }

    /** The order answers appear in. The original position 0 is the correct one. */
    private List<Integer> order(SkillTestAttempt attempt, SkillQuestion question) {
        List<Integer> order = new ArrayList<>(IntStream.range(0, question.optionList().size()).boxed().toList());
        Collections.shuffle(order, new Random(attempt.getShuffle() ^ question.getId().getLeastSignificantBits()));
        return order;
    }

    private ProfessionalEvaluation passedWriteUps(StepRequest request) {
        return evaluations.findByUserIdAndCareer(request.userId(), request.career())
                .filter(ProfessionalEvaluation::isWriteUpPassed)
                .orElseThrow(() -> new IllegalArgumentException("Pass the write-up check first."));
    }

    private String code() {
        StringBuilder code = new StringBuilder("GUMMI-");
        for (int i = 0; i < 8; i++) {
            code.append(CODE_LETTERS.charAt(random.nextInt(CODE_LETTERS.length())));
        }
        return code.toString();
    }
}

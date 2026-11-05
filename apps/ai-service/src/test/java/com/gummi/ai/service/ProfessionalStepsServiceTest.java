package com.gummi.ai.service;

import com.gummi.ai.dto.SkillTestView;
import com.gummi.ai.dto.StepRequest;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ProfessionalDecision;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.model.SkillQuestion;
import com.gummi.ai.model.SkillTestAttempt;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import com.gummi.ai.repository.SkillQuestionRepository;
import com.gummi.ai.repository.SkillTestAttemptRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProfessionalStepsServiceTest {

    private static final CareerCategory CAREER = CareerCategory.FILM_MAKING;

    private final UUID userId = UUID.randomUUID();

    private ProfessionalEvaluation evaluation;
    private SkillTestAttemptRepository attempts;
    private SkillQuestionRepository questions;
    private ProfessionalEvaluationService professional;
    private OwnershipChecker checker;
    private ProfessionalStepsService service;
    private final Map<UUID, SkillQuestion> bank = new HashMap<>();
    private SkillTestAttempt current;

    @BeforeEach
    void setUp() {
        ProfessionalEvaluationRepository evaluations = mock(ProfessionalEvaluationRepository.class);
        attempts = mock(SkillTestAttemptRepository.class);
        questions = mock(SkillQuestionRepository.class);
        professional = mock(ProfessionalEvaluationService.class);
        checker = mock(OwnershipChecker.class);
        service = new ProfessionalStepsService(evaluations, questions, attempts, professional, checker);

        evaluation = new ProfessionalEvaluation(userId, CAREER);
        evaluation.start("work");
        evaluation.complete(ProfessionalDecision.PROFESSIONAL, "{}", "model", 80, "{}");
        when(evaluations.findByUserIdAndCareer(userId, CAREER)).thenReturn(Optional.of(evaluation));

        List<SkillQuestion> pool = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            SkillQuestion question = new SkillQuestion(CAREER, "Question " + i, List.of("right", "wrong a", "wrong b", "wrong c"), null);
            ReflectionTestUtils.setField(question, "id", UUID.randomUUID());
            pool.add(question);
            bank.put(question.getId(), question);
        }
        when(questions.findByCareerAndRetiredFalse(CAREER)).thenReturn(pool);
        when(questions.findById(any())).thenAnswer(call -> Optional.ofNullable(bank.get(call.<UUID>getArgument(0))));
        when(attempts.save(any())).thenAnswer(call -> current = call.getArgument(0));
        when(attempts.findFirstByUserIdAndCareerOrderByStartedAtDesc(userId, CAREER))
                .thenAnswer(call -> Optional.ofNullable(current));
    }

    private StepRequest step(String proofId, Map<UUID, Integer> answers) {
        return new StepRequest(userId, CAREER, proofId, answers);
    }

    private void owns() {
        evaluation.confirmOwnership();
    }

    @Test
    void aLiarCantClaimSomeoneElsesWork() {
        when(professional.workOf(any())).thenReturn(List.of(Map.of("id", "p1", "proofLink", "https://vimeo.com/123")));
        service.startOwnership(step("p1", null));
        when(checker.pageContains(any(), any())).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.checkOwnership(step(null, null)));
        assertFalse(evaluation.isOwnershipVerified());
    }

    @Test
    void theCodeOnTheRealPageProvesOwnership() {
        when(professional.workOf(any())).thenReturn(List.of(Map.of("id", "p1", "proofLink", "https://vimeo.com/123")));
        service.startOwnership(step("p1", null));
        assertTrue(evaluation.getOwnershipCode().startsWith("GUMMI-"));
        when(checker.pageContains("https://vimeo.com/123", evaluation.getOwnershipCode())).thenReturn(true);

        service.checkOwnership(step(null, null));

        assertTrue(evaluation.isOwnershipVerified());
    }

    @Test
    void nobodyCanPointTheCheckAtAPageThatIsntTheirWork() {
        when(professional.workOf(any())).thenReturn(List.of(Map.of("id", "p1", "proofLink", "https://vimeo.com/123")));

        assertThrows(IllegalArgumentException.class, () -> service.startOwnership(step("someone-elses", null)));
    }

    @Test
    void theTestWaitsUntilOwnershipIsShown() {
        assertThrows(IllegalArgumentException.class, () -> service.startTest(step(null, null)));
    }

    @Test
    void theTestNeverSendsTheAnswerKey() {
        owns();
        SkillTestView test = service.startTest(step(null, null));

        assertEquals(ProfessionalStepsService.QUESTIONS_PER_TEST, test.questions().size());
        assertTrue(test.questions().get(0).options().contains("right"));
    }

    private Map<UUID, Integer> answers(SkillTestView test, int rightOnes) {
        Map<UUID, Integer> answers = new HashMap<>();
        for (int i = 0; i < test.questions().size(); i++) {
            List<String> options = test.questions().get(i).options();
            answers.put(test.questions().get(i).id(), i < rightOnes ? options.indexOf("right") : options.indexOf("wrong a"));
        }
        return answers;
    }

    @Test
    void passingTheTestCompletesProfessional() {
        owns();
        SkillTestView test = service.startTest(step(null, null));

        service.submitTest(step(null, answers(test, 6)));

        assertTrue(evaluation.isProfessional());
    }

    @Test
    void someoneGuessingFailsAndMustWait() {
        owns();
        SkillTestView test = service.startTest(step(null, null));

        service.submitTest(step(null, answers(test, 5)));

        assertFalse(evaluation.isProfessional());
        assertThrows(IllegalArgumentException.class, () -> service.startTest(step(null, null)));
    }

    @Test
    void answersAfterTheClockDontCount() {
        owns();
        SkillTestView test = service.startTest(step(null, null));
        ReflectionTestUtils.setField(current, "deadline", java.time.Instant.now().minusSeconds(120));

        service.submitTest(step(null, answers(test, 8)));

        assertFalse(evaluation.isProfessional());
    }

    @Test
    void reopeningAfterTheClockRanOutCountsAsAFail() {
        owns();
        service.startTest(step(null, null));
        ReflectionTestUtils.setField(current, "deadline", java.time.Instant.now().minusSeconds(120));

        assertThrows(IllegalArgumentException.class, () -> service.startTest(step(null, null)));
    }

    @Test
    void onlyKnownPublicSitesAreOpened() {
        assertTrue(OwnershipChecker.canCheck("https://github.com/someone/repo"));
        assertTrue(OwnershipChecker.canCheck("https://www.youtube.com/watch?v=abc"));
        assertTrue(OwnershipChecker.canCheck("https://my-app.vercel.app/"));

        assertFalse(OwnershipChecker.canCheck("http://github.com/someone/repo"));
        assertFalse(OwnershipChecker.canCheck("https://localhost/admin"));
        assertFalse(OwnershipChecker.canCheck("https://169.254.169.254/latest/meta-data"));
        assertFalse(OwnershipChecker.canCheck("https://github.com.evil.example/x"));
        assertFalse(OwnershipChecker.canCheck("https://user@github.com/x"));
        assertFalse(OwnershipChecker.canCheck("https://github.com:8080/x"));
    }
}

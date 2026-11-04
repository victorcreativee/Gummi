package com.gummi.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.dto.MySkillEvaluation;
import com.gummi.ai.model.SkillEvaluation;
import com.gummi.ai.repository.SkillEvaluationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class SkillEvaluationServiceTest {

    private final UUID userId = UUID.randomUUID();

    private EvidenceClient evidence;
    private SkillEvaluationRepository evaluations;
    private ProofReader reader;
    private SkillEvaluationRunner runner;
    private SkillEvaluationService service;

    @BeforeEach
    void setUp() {
        evidence = mock(EvidenceClient.class);
        evaluations = mock(SkillEvaluationRepository.class);
        reader = mock(ProofReader.class);
        runner = mock(SkillEvaluationRunner.class);
        service = new SkillEvaluationService(evidence, evaluations, reader, runner, new ObjectMapper());

        when(reader.isConfigured()).thenReturn(true);
        when(evidence.skills(userId)).thenReturn(List.of("Figma"));
        when(evidence.proofs(userId)).thenReturn(List.of(Map.of("id", "p1", "title", "A checkout", "reviewStatus", "VERIFIED")));
        when(evidence.reviews(any())).thenReturn(List.of());
        when(evaluations.findByUserId(userId)).thenReturn(Optional.empty());
        when(evaluations.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void withoutAKeyNothingIsSentToTheModel() {
        when(reader.isConfigured()).thenReturn(false);
        MySkillEvaluation result = service.request(userId);
        assertFalse(result.available());
        verifyNoInteractions(runner);
    }

    @Test
    void anEvaluationNeedsSkillsAndWork() {
        when(evidence.proofs(userId)).thenReturn(List.of());
        assertThrows(IllegalArgumentException.class, () -> service.request(userId));
        verifyNoInteractions(runner);
    }

    @Test
    void newWorkStartsAnEvaluationInTheBackground() {
        service.request(userId);
        verify(runner).run(any(), anyString());
    }

    @Test
    void unchangedWorkIsNeverPaidForTwice() {
        // What a finished evaluation of this exact evidence looks like.
        String text = EvidenceText.of(List.of("Figma"), evidence.proofs(userId), Map.of("p1", List.of()));
        SkillEvaluation done = new SkillEvaluation(userId);
        done.start(EvidenceText.fingerprint(text));
        done.complete("{\"overall\":\"Good\",\"skills\":[]}", "model");
        when(evaluations.findByUserId(userId)).thenReturn(Optional.of(done));

        MySkillEvaluation result = service.request(userId);

        assertTrue(result.current());
        assertEquals("Good", result.reading().overall());
        verifyNoInteractions(runner);
    }

    @Test
    void aRunningEvaluationIsNotStartedAgain() {
        SkillEvaluation running = new SkillEvaluation(userId);
        running.start("earlier");
        when(evaluations.findByUserId(userId)).thenReturn(Optional.of(running));

        service.request(userId);

        verifyNoInteractions(runner);
    }
}

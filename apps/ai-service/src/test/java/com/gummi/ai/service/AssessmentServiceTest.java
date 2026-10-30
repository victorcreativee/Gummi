package com.gummi.ai.service;

import com.gummi.ai.dto.FirstRead;
import com.gummi.ai.model.AssessmentStatus;
import com.gummi.ai.model.EvidenceStrength;
import com.gummi.ai.model.ProofAssessment;
import com.gummi.ai.repository.ProofAssessmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AssessmentServiceTest {

    private final UUID proofId = UUID.randomUUID();

    private ProofAssessmentRepository assessments;
    private ProofReader reader;
    private AssessmentRunner runner;
    private AssessmentService service;

    @BeforeEach
    void setUp() {
        assessments = mock(ProofAssessmentRepository.class);
        reader = mock(ProofReader.class);
        runner = mock(AssessmentRunner.class);
        service = new AssessmentService(assessments, reader, runner);
        when(assessments.findByProofId(proofId)).thenReturn(Optional.empty());
        when(assessments.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void withoutAKeyNothingIsSentToTheModel() {
        when(reader.isConfigured()).thenReturn(false);
        assertEquals(AssessmentStatus.UNAVAILABLE, service.request(proofId, false).getStatus());
        verifyNoInteractions(runner);
    }

    @Test
    void withAKeyTheReadStartsInTheBackground() {
        when(reader.isConfigured()).thenReturn(true);
        assertEquals(AssessmentStatus.PENDING, service.request(proofId, false).getStatus());
        verify(runner).run(proofId);
    }

    @Test
    void readyAndRunningReadsAreNotRepeated() {
        when(reader.isConfigured()).thenReturn(true);
        ProofAssessment running = new ProofAssessment(proofId, AssessmentStatus.PENDING);
        when(assessments.findByProofId(proofId)).thenReturn(Optional.of(running));
        service.request(proofId, false);

        running.complete(new FirstRead(EvidenceStrength.ADEQUATE, "s", List.of(), List.of(), List.of()), "m");
        service.request(proofId, false);
        verifyNoInteractions(runner);
    }

    @Test
    void editedProofGetsAFreshRead() {
        when(reader.isConfigured()).thenReturn(true);
        ProofAssessment ready = new ProofAssessment(proofId, AssessmentStatus.PENDING);
        ready.complete(new FirstRead(EvidenceStrength.STRONG, "s", List.of(), List.of(), List.of()), "m");
        when(assessments.findByProofId(proofId)).thenReturn(Optional.of(ready));
        assertEquals(AssessmentStatus.PENDING, service.request(proofId, true).getStatus());
        verify(runner).run(proofId);
    }

    @Test
    void failedReadIsRetried() {
        when(reader.isConfigured()).thenReturn(true);
        ProofAssessment failed = new ProofAssessment(proofId, AssessmentStatus.PENDING);
        failed.fail("boom");
        when(assessments.findByProofId(proofId)).thenReturn(Optional.of(failed));
        assertEquals(AssessmentStatus.PENDING, service.request(proofId, false).getStatus());
        verify(runner).run(proofId);
    }

    @Test
    void readKeepsAtMostThreeOneLineItems() {
        ProofAssessment assessment = new ProofAssessment(proofId, AssessmentStatus.PENDING);
        assessment.complete(new FirstRead(EvidenceStrength.THIN, "s",
                List.of("one", "two\nlines", "three", "four"), List.of(), List.of()), "m");
        assertEquals(List.of("one", "two lines", "three"), assessment.getStrengths());
    }

    @Test
    void proofTextLeavesOutEmptyFieldsAndAddsTheChallenge() {
        String text = ProofText.of(
                Map.of("title", "Checkout", "description", "A checkout.", "process", " "),
                Map.of("title", "Fix checkout", "brief", "Shops lose buyers.", "deliverables", "A Figma link."));
        assertTrue(text.startsWith("Title: Checkout\nSummary: A checkout."));
        assertFalse(text.contains("Process"));
        assertTrue(text.contains("Answers the challenge: Fix checkout"));
    }
}

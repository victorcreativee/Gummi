package com.gummi.ai.service;

import com.gummi.ai.dto.ExpertRequest;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ProfessionalDecision;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.repository.ExpertCareerRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExpertServiceTest {

    private static final CareerCategory CAREER = CareerCategory.ANIMATION;

    private final UUID userId = UUID.randomUUID();
    private final List<UUID> professionals = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

    private ProfessionalEvaluationRepository evaluations;
    private ExpertCareerRepository experts;
    private ProfessionalEvaluationService professional;
    private EvidenceClient evidence;
    private ExpertService service;
    private ProfessionalEvaluation evaluation;

    private ProfessionalEvaluation passed(UUID id) {
        ProfessionalEvaluation e = new ProfessionalEvaluation(id, CAREER);
        e.start("work");
        e.complete(ProfessionalDecision.PROFESSIONAL, "{}", "model", 80, "{}");
        e.confirmOwnership();
        e.passTest();
        return e;
    }

    @BeforeEach
    void setUp() {
        evaluations = mock(ProfessionalEvaluationRepository.class);
        experts = mock(ExpertCareerRepository.class);
        professional = mock(ProfessionalEvaluationService.class);
        evidence = mock(EvidenceClient.class);
        service = new ExpertService(evaluations, experts, professional, evidence);

        evaluation = passed(userId);
        ReflectionTestUtils.setField(evaluation, "professionalAt", Instant.now().minus(Duration.ofDays(31)));
        when(evaluations.findByUserIdAndCareer(userId, CAREER)).thenReturn(Optional.of(evaluation));
        when(evaluations.findByUserIdAndCareer(any(), any())).thenAnswer(call -> {
            UUID id = call.getArgument(0);
            return id.equals(userId) ? Optional.of(evaluation)
                    : professionals.contains(id) ? Optional.of(passed(id)) : Optional.empty();
        });
        when(professional.workOf(any())).thenReturn(verifiedWork(3));
        when(evidence.reviews(any())).thenReturn(reviewsBy(professionals, "MEMBER"));
        when(evidence.reputation(userId)).thenReturn(Map.of("overall", 4.5, "ratingCount", 2));
        when(evidence.promoteToExpert(userId)).thenReturn(Map.of("role", "EXPERT", "token", "new-token"));
    }

    private List<Map<String, Object>> verifiedWork(int count) {
        List<Map<String, Object>> work = new ArrayList<>();
        for (int i = 0; i < count; i++) work.add(Map.of("id", "p" + i, "reviewStatus", "VERIFIED"));
        return work;
    }

    private List<Map<String, Object>> reviewsBy(List<UUID> people, String role) {
        return people.stream().<Map<String, Object>>map(id -> Map.of("reviewerId", id.toString(), "reviewerRole", role)).toList();
    }

    private ExpertRequest claim(String role) {
        return new ExpertRequest(userId, role, CAREER);
    }

    private void refused() {
        assertThrows(IllegalArgumentException.class, () -> service.claim(claim("MEMBER")));
        verify(evidence, never()).promoteToExpert(any());
    }

    @Test
    void meetingEveryPartMakesAnExpert() {
        assertEquals("EXPERT", service.claim(claim("MEMBER")).get("role"));
        verify(experts).save(any());
    }

    @Test
    void itTakesThirtyDays() {
        ReflectionTestUtils.setField(evaluation, "professionalAt", Instant.now().minus(Duration.ofDays(29)));
        refused();
    }

    @Test
    void itTakesThreeVerifiedProofsInTheCareer() {
        when(professional.workOf(any())).thenReturn(verifiedWork(2));
        refused();
    }

    @Test
    void throwawayAccountsDontCountAsReviewers() {
        when(evidence.reviews(any())).thenReturn(reviewsBy(
                List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()), "MEMBER"));
        refused();
    }

    @Test
    void anExpertCountsAsAQualifiedReviewer() {
        when(evidence.reviews(any())).thenReturn(reviewsBy(
                List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()), "EXPERT"));

        assertEquals("EXPERT", service.claim(claim("MEMBER")).get("role"));
    }

    @Test
    void itTakesGoodRatingsFromTeammates() {
        when(evidence.reputation(userId)).thenReturn(Map.of("overall", 3.9, "ratingCount", 5));
        refused();
    }

    @Test
    void noRatingsYetIsNotEnough() {
        when(evidence.reputation(userId)).thenReturn(Map.of("ratingCount", 0));
        refused();
    }

    @Test
    void someoneWhoIsntAProfessionalCantClaim() {
        doReturn(Optional.empty()).when(evaluations).findByUserIdAndCareer(any(), any());
        refused();
    }

    @Test
    void organizationsCantClaim() {
        assertThrows(IllegalArgumentException.class, () -> service.claim(claim("ORGANIZATION")));
    }
}

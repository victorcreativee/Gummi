package com.gummi.user.service;

import com.gummi.user.dto.UpsertProfileRequest;
import com.gummi.user.model.BuilderProfile;
import com.gummi.user.repository.BuilderProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BuilderProfileServiceTest {

    private final UUID userId = UUID.randomUUID();

    private BuilderProfileRepository profiles;
    private BuilderProfileService service;

    @BeforeEach
    void setUp() {
        profiles = mock(BuilderProfileRepository.class);
        service = new BuilderProfileService(profiles);
        when(profiles.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private UpsertProfileRequest request(String field, String goal, boolean onboarded) {
        UpsertProfileRequest request = new UpsertProfileRequest();
        ReflectionTestUtils.setField(request, "userId", userId);
        ReflectionTestUtils.setField(request, "headline", "Designer");
        ReflectionTestUtils.setField(request, "careerCategory", field);
        ReflectionTestUtils.setField(request, "goal", goal);
        ReflectionTestUtils.setField(request, "onboarded", onboarded);
        return request;
    }

    @Test
    void finishingTheWelcomeRecordsFieldGoalAndTime() {
        when(profiles.findByUserId(userId)).thenReturn(Optional.empty());
        BuilderProfile saved = service.upsertProfile(request("CREATIVE_DESIGN", "GET_HIRED", true));
        assertEquals("CREATIVE_DESIGN", saved.getCareerCategory());
        assertEquals("GET_HIRED", saved.getGoal());
        assertNotNull(saved.getOnboardedAt());
    }

    @Test
    void theProfileEditorLeavesWelcomeAnswersAlone() {
        BuilderProfile existing = new BuilderProfile();
        existing.setCareerCategory("SOFTWARE_ENGINEERING");
        existing.setGoal("FIND_TEAM");
        existing.markOnboarded();
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(existing));

        BuilderProfile saved = service.upsertProfile(request(null, null, false));

        assertEquals("SOFTWARE_ENGINEERING", saved.getCareerCategory());
        assertEquals("FIND_TEAM", saved.getGoal());
        assertNotNull(saved.getOnboardedAt());
    }
}

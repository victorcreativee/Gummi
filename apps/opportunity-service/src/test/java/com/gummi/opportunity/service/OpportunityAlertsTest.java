package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.AlertRequests;
import com.gummi.opportunity.dto.TrustSnapshot;
import com.gummi.opportunity.model.CareerCategory;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.model.OpportunityAlert;
import com.gummi.opportunity.repository.OpportunityAlertRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.gummi.opportunity.model.CareerCategory.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OpportunityAlertsTest {

    private final UUID memberId = UUID.randomUUID();
    private final UUID posterId = UUID.randomUUID();
    private OpportunityAlertRepository repo;
    private TrustClient trust;
    private Notifier notifier;
    private OpportunityAlerts alerts;

    @BeforeEach
    void setUp() {
        repo = mock(OpportunityAlertRepository.class);
        trust = mock(TrustClient.class);
        notifier = mock(Notifier.class);
        alerts = new OpportunityAlerts(repo, trust, notifier, Runnable::run);
        when(repo.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private AlertRequests.Update update(String role, List<CareerCategory> careers) {
        return new AlertRequests.Update(memberId, "Aline", role, careers);
    }

    @Test
    void membersFollowUpToFourFields() {
        AlertRequests.View view = alerts.update(update("MEMBER", List.of(GRAPHIC_DESIGN, ANIMATION, GRAPHIC_DESIGN)));
        verify(repo).save(argThat(a -> a.getCareers().equals(List.of(GRAPHIC_DESIGN, ANIMATION))));
        assertTrue(view.canFollow());

        assertThrows(BadRequestException.class, () -> alerts.update(update("MEMBER",
                List.of(GRAPHIC_DESIGN, ANIMATION, FILM_MAKING, MOTION_DESIGN, TECH_SCIENCE))));
    }

    @Test
    void anEmptyListTurnsAlertsOff() {
        alerts.update(update("EXPERT", List.of()));
        verify(repo).deleteById(memberId);
        verify(repo, never()).save(any());
    }

    @Test
    void postersCannotFollow() {
        assertThrows(NotAllowedException.class, () -> alerts.update(update("ORGANIZATION", List.of(ANIMATION))));
        assertFalse(alerts.mine(new Actor(memberId, "Org", "PARTNER")).canFollow());
    }

    @Test
    void onlyQualifiedFollowersOfThatExactFieldAreTold() {
        UUID qualified = UUID.randomUUID(), short1 = UUID.randomUUID(), other = UUID.randomUUID();
        UUID notPro = UUID.randomUUID(), expert = UUID.randomUUID();
        when(repo.findByCareersContainingOrderByUpdatedAtAsc(eq("ANIMATION"), any())).thenReturn(List.of(
                follower(qualified, ANIMATION), follower(short1, ANIMATION, GRAPHIC_DESIGN),
                follower(other, FILM_MAKING), follower(posterId, ANIMATION),
                follower(notPro, ANIMATION), expert(expert, ANIMATION)));
        when(trust.professionalCareersOf(any())).thenReturn(List.of("ANIMATION"));
        when(trust.professionalCareersOf(notPro)).thenReturn(List.of("FILM_MAKING"));
        when(trust.professionalCareersOf(expert)).thenReturn(List.of());
        when(trust.trustOf(notPro)).thenReturn(new TrustSnapshot(5, 4.8, 3));
        when(trust.trustOf(expert)).thenReturn(new TrustSnapshot(4, 4.6, 2));
        when(trust.trustOf(qualified)).thenReturn(new TrustSnapshot(3, 4.5, 2));
        when(trust.trustOf(short1)).thenReturn(new TrustSnapshot(1, null, 0));
        when(trust.trustOf(posterId)).thenReturn(new TrustSnapshot(9, 5.0, 4));

        alerts.announce(opportunity(ANIMATION, 2));

        verify(notifier).send(eq(qualified), contains("Animation"), startsWith("/opportunities/"));
        verify(notifier).send(eq(expert), any(), any());
        verify(notifier, times(2)).send(any(), any(), any());
        verify(trust, never()).trustOf(other);
    }

    @Test
    void whenTrustCannotBeReadNobodyIsToldTheyQualify() {
        UUID follower = UUID.randomUUID();
        when(repo.findByCareersContainingOrderByUpdatedAtAsc(any(), any())).thenReturn(List.of(follower(follower, ANIMATION)));
        when(trust.trustOf(follower)).thenThrow(new RuntimeException("proof-service down"));

        alerts.announce(opportunity(ANIMATION, 0));

        verify(notifier, never()).send(any(), any(), any());
    }

    @Test
    void mineReadsSavedFields() {
        when(repo.findById(memberId)).thenReturn(Optional.of(follower(memberId, FILM_MAKING)));
        assertEquals(List.of(FILM_MAKING), alerts.mine(new Actor(memberId, "Aline", "MEMBER")).careers());
    }

    private static OpportunityAlert follower(UUID id, CareerCategory... careers) {
        OpportunityAlert alert = new OpportunityAlert(id);
        alert.setCareers(List.of(careers));
        alert.setRole("MEMBER");
        return alert;
    }

    private static OpportunityAlert expert(UUID id, CareerCategory... careers) {
        OpportunityAlert alert = follower(id, careers);
        alert.setRole("EXPERT");
        return alert;
    }

    private Opportunity opportunity(CareerCategory career, int minProofs) {
        Opportunity o = new Opportunity();
        ReflectionTestUtils.setField(o, "id", UUID.randomUUID());
        o.setTitle("Character animator");
        o.setCareerCategory(career);
        o.setMinVerifiedProofs(minProofs);
        o.setPosterId(posterId);
        o.setPosterName("Kigali Studio");
        return o;
    }
}

package com.gummi.opportunity.service;

import com.gummi.opportunity.dto.Actor;
import com.gummi.opportunity.dto.TalentRequests;
import com.gummi.opportunity.model.Opportunity;
import com.gummi.opportunity.model.TalentList;
import com.gummi.opportunity.model.TalentPick;
import com.gummi.opportunity.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TalentServiceTest {

    private final UUID poster = UUID.randomUUID();
    private final UUID person = UUID.randomUUID();
    private final UUID opportunityId = UUID.randomUUID();

    private TalentListRepository lists;
    private TalentPickRepository picks;
    private TalentInviteRepository invites;
    private ApplicationRepository applications;
    private Notifier notifier;
    private TalentService service;
    private Opportunity opportunity;
    private TalentList list;

    @BeforeEach
    void setUp() {
        lists = mock(TalentListRepository.class);
        picks = mock(TalentPickRepository.class);
        invites = mock(TalentInviteRepository.class);
        OpportunityRepository opportunities = mock(OpportunityRepository.class);
        applications = mock(ApplicationRepository.class);
        notifier = mock(Notifier.class);
        service = new TalentService(lists, picks, invites, opportunities, applications, notifier);

        opportunity = new Opportunity();
        ReflectionTestUtils.setField(opportunity, "id", opportunityId);
        opportunity.setPosterId(poster);
        opportunity.setTitle("Brand designer for a coffee cooperative");
        when(opportunities.findById(opportunityId)).thenReturn(Optional.of(opportunity));

        list = new TalentList(poster, "Brand designers");
        ReflectionTestUtils.setField(list, "id", UUID.randomUUID());
        when(lists.findById(list.getId())).thenReturn(Optional.of(list));
        when(lists.save(any())).thenAnswer(c -> c.getArgument(0));
        when(picks.save(any())).thenAnswer(c -> c.getArgument(0));
        when(invites.save(any())).thenAnswer(c -> c.getArgument(0));
    }

    private Actor actor(UUID id, String role) {
        return new Actor(id, "Kigali Studio", role);
    }

    private TalentRequests.Invite invite() {
        return new TalentRequests.Invite(poster, "Kigali Studio", "ORGANIZATION", opportunityId, person);
    }

    @Test
    void onlyPostersCanUseTalentSearch() {
        assertThrows(NotAllowedException.class, () -> service.mine(actor(person, "MEMBER")));
        assertThrows(NotAllowedException.class,
                () -> service.createList(new TalentRequests.NewList(person, "Aline", "MEMBER", "Mine")));
        assertNotNull(service.mine(actor(poster, "PARTNER")));
    }

    @Test
    void listsAreCappedAndNamedOnce() {
        when(lists.existsByOwnerIdAndNameIgnoreCase(poster, "Brand designers")).thenReturn(true);
        var same = new TalentRequests.NewList(poster, "K", "ORGANIZATION", " Brand designers ");
        assertTrue(assertThrows(NotAllowedException.class, () -> service.createList(same)).getMessage().contains("already have"));

        when(lists.countByOwnerId(poster)).thenReturn((long) TalentService.MAX_LISTS);
        var another = new TalentRequests.NewList(poster, "K", "ORGANIZATION", "Animators");
        assertThrows(NotAllowedException.class, () -> service.createList(another));
    }

    @Test
    void someoneElsesListIsNotFound() {
        UUID stranger = UUID.randomUUID();
        var pick = new TalentRequests.Pick(stranger, "X", "ORGANIZATION", person, "Aline", null);
        assertThrows(NotFoundException.class, () -> service.savePick(list.getId(), pick));
        assertThrows(NotFoundException.class, () -> service.removeList(list.getId(), actor(stranger, "ORGANIZATION")));
    }

    @Test
    void savingTheSamePersonAgainUpdatesTheNote() {
        TalentPick existing = new TalentPick(list.getId(), person);
        existing.describe("Aline", "Strong logo work");
        when(picks.findByListIdAndUserId(list.getId(), person)).thenReturn(Optional.of(existing));

        TalentPick saved = service.savePick(list.getId(),
                new TalentRequests.Pick(poster, "K", "ORGANIZATION", person, "Aline", "  Ask about packaging  "));
        assertSame(existing, saved);
        assertEquals("Ask about packaging", saved.getNote());
        verify(picks, never()).countByListId(any());
    }

    @Test
    void aFullListTakesNoOneNew() {
        when(picks.findByListIdAndUserId(list.getId(), person)).thenReturn(Optional.empty());
        when(picks.countByListId(list.getId())).thenReturn((long) TalentService.MAX_PICKS);
        var pick = new TalentRequests.Pick(poster, "K", "ORGANIZATION", person, "Aline", null);
        assertThrows(NotAllowedException.class, () -> service.savePick(list.getId(), pick));
    }

    @Test
    void invitingTellsThePersonOnce() {
        service.invite(invite());
        verify(notifier).send(eq(person), contains("invited you to apply"), eq("/opportunities/" + opportunityId));

        when(invites.existsByOpportunityIdAndUserId(opportunityId, person)).thenReturn(true);
        assertTrue(assertThrows(NotAllowedException.class, () -> service.invite(invite())).getMessage().contains("already invited"));
    }

    @Test
    void noInvitesToOthersOpportunitiesClosedOnesOrPeopleWhoApplied() {
        var other = new TalentRequests.Invite(UUID.randomUUID(), "X", "ORGANIZATION", opportunityId, person);
        assertThrows(NotAllowedException.class, () -> service.invite(other));

        when(applications.existsByOpportunityIdAndApplicantId(opportunityId, person)).thenReturn(true);
        assertThrows(NotAllowedException.class, () -> service.invite(invite()));

        opportunity.setClosesOn(LocalDate.now().minusDays(1));
        assertTrue(assertThrows(NotAllowedException.class, () -> service.invite(invite())).getMessage().contains("closed"));
        verifyNoInteractions(notifier);
    }

    @Test
    void invitationsAreLimitedPerDay() {
        when(invites.countByPosterIdAndSentAtAfter(eq(poster), any())).thenReturn((long) TalentService.INVITES_PER_DAY);
        assertTrue(assertThrows(NotAllowedException.class, () -> service.invite(invite())).getMessage().contains("tomorrow"));
        assertEquals(0, service.mine(actor(poster, "ORGANIZATION")).invitesLeftToday());
    }
}

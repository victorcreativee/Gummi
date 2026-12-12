package com.gummi.project.service;

import com.gummi.project.dto.*;
import com.gummi.project.model.*;
import com.gummi.project.repository.ProjectMemberRepository;
import com.gummi.project.repository.ProjectRepository;
import com.gummi.project.repository.TeammateRatingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.contains;

class ProjectServiceTest {

    private final UUID projectId = UUID.randomUUID();
    private final UUID leadId = UUID.randomUUID();
    private final UUID memberId = UUID.randomUUID();
    private final UUID outsiderId = UUID.randomUUID();

    private ProjectMemberRepository members;
    private TeammateRatingRepository ratings;
    private ProjectService service;
    private Project project;

    private Notifier notifier;
    private ProfessionalClient professionals;

    @BeforeEach
    void setUp() {
        ProjectRepository projects = mock(ProjectRepository.class);
        members = mock(ProjectMemberRepository.class);
        ratings = mock(TeammateRatingRepository.class);
        notifier = mock(Notifier.class);
        professionals = mock(ProfessionalClient.class);
        when(professionals.careersOf(any())).thenReturn(List.of("MOTION_DESIGN"));
        service = new ProjectService(projects, members, ratings, notifier, professionals, mock(MatchClient.class));

        project = new Project();
        project.setOwnerId(leadId);
        project.setTeamSize(3);
        when(projects.findById(projectId)).thenReturn(Optional.of(project));
        when(projects.save(any())).thenAnswer(call -> call.getArgument(0));
        when(members.save(any())).thenAnswer(call -> call.getArgument(0));
        when(members.findByProjectIdAndUserId(any(), any())).thenReturn(Optional.empty());
        teamOf(1);
    }

    @Test
    void aMemberWhoIsntAProfessionalCantJoin() {
        when(professionals.careersOf(memberId)).thenReturn(List.of());

        assertThrows(NotAllowedException.class, () -> service.requestToJoin(projectId, join(memberId, "MEMBER")));
        verify(members, never()).save(any());
    }

    @Test
    void anExpertDoesntNeedTheEvaluationToJoin() {
        when(professionals.careersOf(memberId)).thenReturn(List.of());

        assertNotNull(service.requestToJoin(projectId, join(memberId, "EXPERT")));
    }

    private void teamOf(long size) {
        when(members.countByProjectIdAndStatus(projectId, MemberStatus.ACCEPTED)).thenReturn(size);
    }

    private void onTeam(UUID userId) {
        ProjectMember member = new ProjectMember();
        member.setUserId(userId);
        member.accept();
        when(members.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
    }

    private JoinRequest join(UUID userId, String role) {
        return new JoinRequest(userId, "Someone", role, "Designer", null);
    }

    private RatingRequest rating(UUID rater, UUID ratee) {
        return new RatingRequest(rater, "Someone", "MEMBER", ratee, 5, 4, 4, 5);
    }

    @Test
    void memberCanAskToJoinARecruitingTeam() {
        ProjectMember request = service.requestToJoin(projectId, join(memberId, "MEMBER"));
        assertEquals(MemberStatus.REQUESTED, request.getStatus());
    }

    @Test
    void organizationsAndPartnersCannotJoinTeams() {
        assertThrows(NotAllowedException.class, () -> service.requestToJoin(projectId, join(memberId, "ORGANIZATION")));
        assertThrows(NotAllowedException.class, () -> service.requestToJoin(projectId, join(memberId, "PARTNER")));
    }

    @Test
    void fullTeamTakesNoRequests() {
        teamOf(3);
        assertThrows(NotAllowedException.class, () -> service.requestToJoin(projectId, join(memberId, "MEMBER")));
    }

    @Test
    void onlyTheLeadDecidesRequests() {
        DecisionRequest decision = new DecisionRequest(outsiderId, "Someone", "MEMBER", true);
        assertThrows(NotAllowedException.class, () -> service.decide(projectId, UUID.randomUUID(), decision));
    }

    @Test
    void soloProjectCannotBeCompleted() {
        StatusRequest complete = new StatusRequest(leadId, "Lead", "MEMBER", ProjectStatus.COMPLETED);
        assertThrows(NotAllowedException.class, () -> service.setStatus(projectId, complete));
    }

    @Test
    void completedProjectStaysCompleted() {
        teamOf(2);
        service.setStatus(projectId, new StatusRequest(leadId, "Lead", "MEMBER", ProjectStatus.COMPLETED));
        assertThrows(NotAllowedException.class, () -> service.setStatus(projectId,
                new StatusRequest(leadId, "Lead", "MEMBER", ProjectStatus.IN_PROGRESS)));
    }

    @Test
    void ratingsWaitUntilTheProjectIsCompleted() {
        onTeam(leadId);
        onTeam(memberId);
        assertThrows(NotAllowedException.class, () -> service.rate(projectId, rating(leadId, memberId)));
    }

    @Test
    void teammatesRateEachOtherOnceAfterCompletion() {
        project.setStatus(ProjectStatus.COMPLETED);
        onTeam(leadId);
        onTeam(memberId);

        assertEquals(memberId, service.rate(projectId, rating(leadId, memberId)).rateeId());

        when(ratings.existsByProjectIdAndRaterIdAndRateeId(projectId, leadId, memberId)).thenReturn(true);
        assertThrows(NotAllowedException.class, () -> service.rate(projectId, rating(leadId, memberId)));
    }

    @Test
    void outsidersAndSelfRatingsAreRefused() {
        project.setStatus(ProjectStatus.COMPLETED);
        onTeam(leadId);
        onTeam(memberId);

        assertThrows(NotAllowedException.class, () -> service.rate(projectId, rating(outsiderId, memberId)));
        assertThrows(NotAllowedException.class, () -> service.rate(projectId, rating(leadId, outsiderId)));
        assertThrows(NotAllowedException.class, () -> service.rate(projectId, rating(leadId, leadId)));
    }

    @Test
    void reputationAveragesEveryRatingReceived() {
        UUID other = UUID.randomUUID();
        Reputation reputation = ProjectService.reputationOf(List.of(
                new TeammateRating(projectId, leadId, memberId, 5, 4, 3, 5),
                new TeammateRating(other, leadId, memberId, 4, 4, 4, 4)
        ));

        assertEquals(2, reputation.ratingCount());
        assertEquals(2, reputation.projectCount());
        assertEquals(4.5, reputation.reliability());
        assertEquals(3.5, reputation.communication());
        assertEquals(4.1, reputation.overall());
        assertNull(ProjectService.reputationOf(List.of()).overall());
    }

    private UpdateProjectRequest edit(UUID actor, int teamSize) {
        return new UpdateProjectRequest(actor, "Someone", "MEMBER", "New name",
                "A longer description of what the team will build together.", null, null, teamSize);
    }

    @Test
    void onlyTheLeadEditsAndNotBelowTheCurrentTeam() {
        assertThrows(NotAllowedException.class, () -> service.updateProject(projectId, edit(outsiderId, 4)));

        teamOf(3);
        assertThrows(NotAllowedException.class, () -> service.updateProject(projectId, edit(leadId, 2)));

        Project updated = service.updateProject(projectId, edit(leadId, 5));
        assertEquals("New name", updated.getTitle());
        assertEquals(5, updated.getTeamSize());
    }

    @Test
    void completedProjectCannotBeEdited() {
        project.setStatus(ProjectStatus.COMPLETED);
        assertThrows(NotAllowedException.class, () -> service.updateProject(projectId, edit(leadId, 4)));
    }

    @Test
    void membersCanLeaveUntilCompletionButTheLeadCannot() {
        Actor lead = new Actor(leadId, "Lead", "MEMBER");
        Actor member = new Actor(memberId, "Someone", "MEMBER");
        assertThrows(NotAllowedException.class, () -> service.leave(projectId, lead));
        assertThrows(NotFoundException.class, () -> service.leave(projectId, member));

        onTeam(memberId);
        service.leave(projectId, member);
        verify(members).delete(any());

        project.setStatus(ProjectStatus.COMPLETED);
        assertThrows(NotAllowedException.class, () -> service.leave(projectId, member));
    }

    @Test
    void leadRemovesTeammatesButNotThemselves() {
        ProjectMember mate = new ProjectMember();
        mate.setProjectId(projectId);
        mate.setUserId(memberId);
        mate.accept();
        UUID mateRow = UUID.randomUUID();
        when(members.findById(mateRow)).thenReturn(Optional.of(mate));

        Actor outsider = new Actor(outsiderId, "Someone", "MEMBER");
        assertThrows(NotAllowedException.class, () -> service.removeMember(projectId, mateRow, outsider));

        service.removeMember(projectId, mateRow, new Actor(leadId, "Lead", "MEMBER"));
        assertEquals(MemberStatus.DECLINED, mate.getStatus());

        ProjectMember leadRow = new ProjectMember();
        leadRow.setProjectId(projectId);
        leadRow.setUserId(leadId);
        leadRow.accept();
        UUID leadRowId = UUID.randomUUID();
        when(members.findById(leadRowId)).thenReturn(Optional.of(leadRow));
        assertThrows(NotAllowedException.class,
                () -> service.removeMember(projectId, leadRowId, new Actor(leadId, "Lead", "MEMBER")));
    }

    @Test
    void aJoinRequestTellsTheLead() {
        service.requestToJoin(projectId, join(memberId, "MEMBER"));
        verify(notifier).send(eq(leadId), contains("asked to join"), any());
    }

    @Test
    void completingAProjectAsksTeammatesToRateButNotTheLead() {
        teamOf(2);
        ProjectMember lead = new ProjectMember();
        lead.setUserId(leadId);
        ProjectMember mate = new ProjectMember();
        mate.setUserId(memberId);
        when(members.findByProjectIdAndStatus(projectId, MemberStatus.ACCEPTED)).thenReturn(List.of(lead, mate));

        service.setStatus(projectId, new StatusRequest(leadId, "Lead", "MEMBER", ProjectStatus.COMPLETED));

        verify(notifier).send(eq(memberId), contains("Rate your teammates"), any());
        verify(notifier, never()).send(eq(leadId), any(), any());
    }

    private InviteRequest invite(UUID who) {
        return new InviteRequest(leadId, "Lead", "MEMBER", who, "Motion designer", null);
    }

    @Test
    void onlyProfessionalsInTheTeamsFieldsCanBeInvited() {
        project.setCareers(List.of("CREATIVE_DESIGN"));
        assertThrows(NotAllowedException.class, () -> service.invite(projectId, invite(outsiderId)));
        verify(members, never()).save(any());
    }

    @Test
    void onlyTheLeadCanInvite() {
        InviteRequest fromSomeoneElse = new InviteRequest(memberId, "Not lead", "MEMBER", outsiderId, "Editor", null);
        assertThrows(NotAllowedException.class, () -> service.invite(projectId, fromSomeoneElse));
    }

    @Test
    void anAcceptedInviteJoinsTheTeam() {
        ProjectMember sent = service.invite(projectId, invite(outsiderId));
        assertEquals(MemberStatus.INVITED, sent.getStatus());
        verify(notifier).send(eq(outsiderId), contains("invited you"), any());

        when(members.findByProjectIdAndUserId(projectId, outsiderId)).thenReturn(Optional.of(sent));
        ProjectMember joined = service.answerInvite(projectId, new DecisionRequest(outsiderId, "Aline", "MEMBER", true));
        assertEquals(MemberStatus.ACCEPTED, joined.getStatus());
        assertNotNull(joined.getJoinedAt());
    }

    @Test
    void decliningAnInviteLeavesNoTrace() {
        ProjectMember sent = service.invite(projectId, invite(outsiderId));
        when(members.findByProjectIdAndUserId(projectId, outsiderId)).thenReturn(Optional.of(sent));
        service.answerInvite(projectId, new DecisionRequest(outsiderId, "Aline", "MEMBER", false));
        verify(members).delete(sent);
    }

    @Test
    void openInvitesCantOutnumberTheSeatsLeft() {
        teamOf(2); // one seat left in a team of three
        when(members.countByProjectIdAndStatus(projectId, MemberStatus.INVITED)).thenReturn(1L);
        assertThrows(NotAllowedException.class, () -> service.invite(projectId, invite(outsiderId)));
    }

    @Test
    void someoneInvitedIsntOnThePublicTeamList() {
        ProjectMember invited = new ProjectMember();
        invited.setUserId(outsiderId);
        invited.invite();
        ProjectMember lead = new ProjectMember();
        lead.setUserId(leadId);
        lead.accept();
        when(members.findByProjectId(projectId)).thenReturn(List.of(lead, invited));
        assertEquals(List.of(lead), service.getMembers(projectId));
    }

    @Test
    void provenWorkAndGoodRatingsRankHigherThanANewcomer() {
        var wanted = TeamMatching.terms("Motion designer for an explainer, After Effects");
        var proven = TeamMatching.score(outsiderId, new MatchClient.Standing(outsiderId, "MOTION_DESIGN", true),
                List.of(new MatchClient.Standing(outsiderId, "MOTION_DESIGN", true)),
                List.of(new MatchClient.ProofLine(UUID.randomUUID(), outsiderId, "Aline", "Explainer for a clinic", "MOTION_DESIGN", "After Effects", true)),
                new Reputation(4, 2, 4.5, 4.5, 4.5, 4.5, 4.5), 1, wanted);
        var newcomer = TeamMatching.score(memberId, new MatchClient.Standing(memberId, "MOTION_DESIGN", false),
                List.of(new MatchClient.Standing(memberId, "MOTION_DESIGN", false)), List.of(), null, 0, wanted);
        assertTrue(proven.score() > newcomer.score());
        assertTrue(proven.reasons().stream().anyMatch(r -> r.contains("“explainer”")));
        assertTrue(newcomer.reasons().contains("No team ratings yet"));
    }

    @Test
    void someoneOnManyActiveTeamsIsShownLower() {
        var standing = new MatchClient.Standing(memberId, "MOTION_DESIGN", false);
        var free = TeamMatching.score(memberId, standing, List.of(standing), List.of(), null, 0, java.util.Set.of());
        var busy = TeamMatching.score(memberId, standing, List.of(standing), List.of(), null, 4, java.util.Set.of());
        assertTrue(busy.score() < free.score());
        assertTrue(busy.reasons().contains("Already on 4 active teams"));
    }
}

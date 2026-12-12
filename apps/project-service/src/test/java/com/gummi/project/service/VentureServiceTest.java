package com.gummi.project.service;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.VentureRequest;
import com.gummi.project.model.*;
import com.gummi.project.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class VentureServiceTest {

    private final UUID lead = UUID.randomUUID();
    private final UUID teammate = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();

    private VentureRepository ventures;
    private VentureMemberRepository founders;
    private VentureInterestRepository interests;
    private ProjectMemberRepository projectMembers;
    private ProjectService projectService;
    private Notifier notifier;
    private VentureService service;
    private Project project;

    @BeforeEach
    void setUp() {
        ventures = mock(VentureRepository.class);
        founders = mock(VentureMemberRepository.class);
        interests = mock(VentureInterestRepository.class);
        projectMembers = mock(ProjectMemberRepository.class);
        projectService = mock(ProjectService.class);
        notifier = mock(Notifier.class);
        ProjectRepository projects = mock(ProjectRepository.class);
        service = new VentureService(ventures, founders, interests, projects, projectMembers, projectService, notifier);

        project = new Project();
        ReflectionTestUtils.setField(project, "id", UUID.randomUUID());
        project.setOwnerId(lead);
        project.setTitle("Market day booking app");
        project.setTeamSize(4);
        project.setStatus(ProjectStatus.COMPLETED);
        project.withMemberCount(3);
        when(projectService.getProject(project.getId())).thenReturn(project);
        when(projectService.getReputations()).thenReturn(Map.of());
        when(projects.findById(project.getId())).thenReturn(Optional.of(project));
        when(projects.findByStatusOrderByCreatedAtDesc(any())).thenReturn(List.of());
        when(ventures.findByProjectId(any())).thenReturn(Optional.empty());
        when(ventures.save(any())).thenAnswer(c -> {
            Venture v = c.getArgument(0);
            if (v.getId() == null) ReflectionTestUtils.setField(v, "id", UUID.randomUUID());
            when(ventures.findById(v.getId())).thenReturn(Optional.of(v));
            return v;
        });
        when(founders.save(any())).thenAnswer(c -> c.getArgument(0));
        when(interests.save(any())).thenAnswer(c -> c.getArgument(0));
        when(founders.findByVentureIdAndUserId(any(), any())).thenReturn(Optional.empty());
        when(interests.findByVentureIdAndFromId(any(), any())).thenReturn(Optional.empty());
    }

    private VentureRequest launchRequest(UUID actor, String role) {
        return new VentureRequest(actor, "Esther", role, project.getId(), "Soko Book", "Market stall bookings by SMS",
                "We built a booking app for Kimironko market traders on Gummi, and stall owners kept using it after we finished.",
                List.of("CREATIVE_DESIGN"), VentureStage.PROTOTYPE, "https://soko.example.com", "Backend developer", true, 5000, "USD",
                "Six months of SMS costs and a part-time developer.");
    }

    @Test
    void theLeadLaunchesFromACompletedProject() {
        VentureService.VentureCard card = service.launch(launchRequest(lead, "EXPERT"));
        assertEquals("Soko Book", card.venture().getName());
        assertTrue(card.signals().get(0).contains("Market day booking app"));
    }

    @Test
    void onlyTheLeadCanLaunch() {
        assertThrows(NotAllowedException.class, () -> service.launch(launchRequest(teammate, "MEMBER")));
    }

    @Test
    void anUnfinishedProjectCantBecomeAVenture() {
        project.setStatus(ProjectStatus.IN_PROGRESS);
        assertThrows(NotAllowedException.class, () -> service.launch(launchRequest(lead, "MEMBER")));
    }

    @Test
    void aProjectBecomesOneVentureOnly() {
        when(ventures.findByProjectId(project.getId())).thenReturn(Optional.of(new Venture(project.getId(), lead, "Esther")));
        assertThrows(NotAllowedException.class, () -> service.launch(launchRequest(lead, "MEMBER")));
    }

    @Test
    void onlyWebAddressesAreAccepted() {
        VentureRequest bad = new VentureRequest(lead, "Esther", "MEMBER", project.getId(), "Soko Book", "Market stall bookings by SMS",
                "We built a booking app for Kimironko market traders on Gummi, and stall owners kept using it after we finished.",
                List.of(), VentureStage.PROTOTYPE, "javascript:alert(1)", null, false, null, null, null);
        assertThrows(NotAllowedException.class, () -> service.launch(bad));
    }

    @Test
    void foundersComeFromTheProjectsTeam() {
        UUID ventureId = service.launch(launchRequest(lead, "MEMBER")).venture().getId();
        Actor esther = new Actor(lead, "Esther", "MEMBER");
        when(projectMembers.findByProjectIdAndUserId(project.getId(), stranger)).thenReturn(Optional.empty());
        assertThrows(NotAllowedException.class, () -> service.invite(ventureId, stranger, "Co-founder", esther));

        ProjectMember mate = new ProjectMember();
        mate.setUserId(teammate);
        mate.setName("Aline");
        mate.accept();
        when(projectMembers.findByProjectIdAndUserId(project.getId(), teammate)).thenReturn(Optional.of(mate));
        VentureMember invite = service.invite(ventureId, teammate, "Co-founder, design", esther);
        assertEquals(VentureMember.Status.INVITED, invite.getStatus());
        verify(notifier).send(eq(teammate), contains("asked you to be a founder"), any());
    }

    @Test
    void membersCantOfferSupportButPartnersCan() {
        UUID ventureId = service.launch(launchRequest(lead, "MEMBER")).venture().getId();
        String note = "We back early teams in Kigali and would like to talk about a small first cheque.";
        assertThrows(NotAllowedException.class,
                () -> service.express(ventureId, VentureInterest.Kind.FUNDING, note, new Actor(stranger, "Someone", "MEMBER")));
        VentureInterest sent = service.express(ventureId, VentureInterest.Kind.FUNDING, note, new Actor(stranger, "Kigali Angels", "PARTNER"));
        assertEquals(VentureInterest.Kind.FUNDING, sent.getKind());
        verify(notifier).send(eq(lead), contains("interested in funding"), any());
    }

    @Test
    void aNoteIsNeededToReachOut() {
        UUID ventureId = service.launch(launchRequest(lead, "MEMBER")).venture().getId();
        assertThrows(NotAllowedException.class,
                () -> service.express(ventureId, VentureInterest.Kind.MENTORING, "hi", new Actor(stranger, "Kigali Angels", "PARTNER")));
    }

    @Test
    void theFounderStays() {
        UUID ventureId = service.launch(launchRequest(lead, "MEMBER")).venture().getId();
        assertThrows(NotAllowedException.class, () -> service.removeFounder(ventureId, lead, new Actor(lead, "Esther", "MEMBER")));
    }
}

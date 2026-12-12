package com.gummi.project.service;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.RoomRequests;
import com.gummi.project.model.*;
import com.gummi.project.repository.ProjectMemberRepository;
import com.gummi.project.repository.ProjectRepository;
import com.gummi.project.repository.ProjectTaskRepository;
import com.gummi.project.repository.ProjectUpdateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TeamRoomTest {

    private final UUID projectId = UUID.randomUUID();
    private final UUID lead = UUID.randomUUID();
    private final UUID mate = UUID.randomUUID();
    private final UUID outsider = UUID.randomUUID();

    private ProjectTaskRepository tasks;
    private ProjectUpdateRepository updates;
    private Notifier notifier;
    private TeamRoom room;
    private Project project;
    private final List<ProjectTask> board = new ArrayList<>();

    @BeforeEach
    void setUp() {
        ProjectRepository projects = mock(ProjectRepository.class);
        ProjectMemberRepository members = mock(ProjectMemberRepository.class);
        tasks = mock(ProjectTaskRepository.class);
        updates = mock(ProjectUpdateRepository.class);
        notifier = mock(Notifier.class);
        room = new TeamRoom(projects, members, tasks, updates, notifier);

        project = new Project();
        ReflectionTestUtils.setField(project, "id", projectId);
        project.setOwnerId(lead);
        project.setTitle("Market day booking app");
        project.setStatus(ProjectStatus.IN_PROGRESS);
        when(projects.findById(projectId)).thenReturn(Optional.of(project));

        ProjectMember leadRow = member(lead, "Esther");
        ProjectMember mateRow = member(mate, "Aline");
        ProjectMember asked = new ProjectMember();
        asked.setUserId(outsider);
        asked.setProjectId(projectId);
        when(members.findByProjectIdAndUserId(projectId, lead)).thenReturn(Optional.of(leadRow));
        when(members.findByProjectIdAndUserId(projectId, mate)).thenReturn(Optional.of(mateRow));
        when(members.findByProjectIdAndUserId(projectId, outsider)).thenReturn(Optional.of(asked));
        when(members.findByProjectIdAndStatus(projectId, MemberStatus.ACCEPTED)).thenReturn(List.of(leadRow, mateRow));

        when(tasks.save(any())).thenAnswer(c -> {
            ProjectTask t = c.getArgument(0);
            if (t.getId() == null) ReflectionTestUtils.setField(t, "id", UUID.randomUUID());
            if (!board.contains(t)) board.add(t);
            when(tasks.findById(t.getId())).thenReturn(Optional.of(t));
            return t;
        });
        when(tasks.findByProjectIdOrderByCreatedAtAsc(projectId)).thenReturn(board);
        when(updates.save(any())).thenAnswer(c -> c.getArgument(0));
    }

    private ProjectMember member(UUID id, String name) {
        ProjectMember m = new ProjectMember();
        m.setUserId(id);
        m.setProjectId(projectId);
        m.setName(name);
        m.accept();
        return m;
    }

    private RoomRequests.Task task(UUID by, String title, UUID assignee) {
        return new RoomRequests.Task(by, "Someone", "MEMBER", title, null, assignee, null);
    }

    private Actor actor(UUID id) {
        return new Actor(id, "Someone", "MEMBER");
    }

    @Test
    void onlyAcceptedTeammatesGetIn() {
        assertThrows(NotFoundException.class, () -> room.room(projectId, actor(outsider)));
        assertThrows(NotFoundException.class, () -> room.room(projectId, actor(UUID.randomUUID())));
        assertThrows(NotFoundException.class, () -> room.addTask(projectId, task(outsider, "Sneak in", null)));
        assertTrue(room.room(projectId, actor(lead)).lead());
        assertFalse(room.room(projectId, actor(mate)).lead());
    }

    @Test
    void tasksGoOnlyToTeammatesAndTheyAreTold() {
        assertThrows(NotAllowedException.class, () -> room.addTask(projectId, task(lead, "Design the booking form", outsider)));

        room.addTask(projectId, task(lead, "Design the booking form", mate));
        verify(notifier).send(eq(mate), contains("gave you a task"), eq("/projects/" + projectId + "/room"));

        room.addTask(projectId, task(mate, "Write the copy", mate));
        verifyNoMoreInteractions(notifier);
    }

    @Test
    void finishedWorkCountsForWhoeverItWasAssignedTo() {
        ProjectTask t = room.addTask(projectId, task(lead, "Design the booking form", mate));
        room.moveTask(projectId, t.getId(), new RoomRequests.Move(lead, "Esther", "EXPERT", ProjectTask.Status.DONE));
        assertEquals(mate, t.getDoneById());

        var aline = room.room(projectId, actor(lead)).team().stream().filter(m -> m.userId().equals(mate)).findFirst().orElseThrow();
        assertEquals(1, aline.done());
        assertEquals(0, aline.open());

        room.moveTask(projectId, t.getId(), new RoomRequests.Move(lead, "Esther", "EXPERT", ProjectTask.Status.DOING));
        assertNull(t.getDoneById());
    }

    @Test
    void onlyTheAuthorOrLeadRemovesAndFinishedWorkStays() {
        ProjectTask t = room.addTask(projectId, task(lead, "Pick a colour palette", null));
        assertThrows(NotAllowedException.class, () -> room.removeTask(projectId, t.getId(), actor(mate)));

        ProjectTask mine = room.addTask(projectId, task(mate, "Test on a phone", null));
        room.moveTask(projectId, mine.getId(), new RoomRequests.Move(mate, "Aline", "MEMBER", ProjectTask.Status.DONE));
        assertThrows(NotAllowedException.class, () -> room.removeTask(projectId, mine.getId(), actor(mate)));

        room.removeTask(projectId, t.getId(), actor(lead));
        verify(tasks).delete(t);
    }

    @Test
    void aCompletedProjectsRoomIsReadOnly() {
        project.setStatus(ProjectStatus.COMPLETED);
        assertFalse(room.room(projectId, actor(mate)).open());
        var error = assertThrows(NotAllowedException.class, () -> room.addTask(projectId, task(mate, "One more thing", null)));
        assertTrue(error.getMessage().contains("completed"));
        assertThrows(NotAllowedException.class,
                () -> room.post(projectId, new RoomRequests.Post(mate, "Aline", "MEMBER", "Late note")));
    }

    @Test
    void dueDatesInThePastAreRefused() {
        var late = new RoomRequests.Task(lead, "E", "EXPERT", "Ship it", null, null, LocalDate.now().minusDays(5));
        assertThrows(NotAllowedException.class, () -> room.addTask(projectId, late));
    }

    @Test
    void updatesAreLimitedPerDay() {
        when(updates.countByProjectIdAndAuthorIdAndCreatedAtAfter(eq(projectId), eq(mate), any())).thenReturn((long) TeamRoom.UPDATES_PER_DAY);
        assertThrows(NotAllowedException.class,
                () -> room.post(projectId, new RoomRequests.Post(mate, "Aline", "MEMBER", "Another one")));
    }
}

package com.gummi.project.service;

import com.gummi.project.dto.CollaborationRecord;
import com.gummi.project.model.*;
import com.gummi.project.repository.ProjectMemberRepository;
import com.gummi.project.repository.ProjectRepository;
import com.gummi.project.repository.ProjectTaskRepository;
import com.gummi.project.repository.TeammateRatingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CollaborationRecordsTest {

    private final UUID me = UUID.randomUUID();
    private final UUID ana = UUID.randomUUID();
    private final UUID ben = UUID.randomUUID();

    private final List<Project> allProjects = new ArrayList<>();
    private final List<ProjectMember> allMembers = new ArrayList<>();
    private final List<ProjectTask> allTasks = new ArrayList<>();
    private final List<TeammateRating> allRatings = new ArrayList<>();
    private CollaborationRecords records;

    @BeforeEach
    void setUp() {
        ProjectRepository projects = mock(ProjectRepository.class);
        ProjectMemberRepository members = mock(ProjectMemberRepository.class);
        ProjectTaskRepository tasks = mock(ProjectTaskRepository.class);
        TeammateRatingRepository ratings = mock(TeammateRatingRepository.class);
        records = new CollaborationRecords(projects, members, tasks, ratings);

        when(members.findByUserIdAndStatus(any(), any())).thenAnswer(c -> allMembers.stream()
                .filter(m -> m.getUserId().equals(c.getArgument(0)) && m.getStatus() == c.getArgument(1)).toList());
        when(projects.findByIdInOrderByCreatedAtDesc(any())).thenAnswer(c -> {
            Collection<UUID> ids = c.getArgument(0);
            return allProjects.stream().filter(p -> ids.contains(p.getId())).toList();
        });
        when(members.findByProjectIdInAndStatus(any(), any())).thenAnswer(c -> {
            Collection<UUID> ids = c.getArgument(0);
            return allMembers.stream().filter(m -> ids.contains(m.getProjectId()) && m.getStatus() == c.getArgument(1)).toList();
        });
        when(tasks.findByDoneById(any())).thenAnswer(c -> allTasks.stream().filter(t -> c.getArgument(0).equals(t.getDoneById())).toList());
        when(ratings.findByRateeId(any())).thenAnswer(c -> allRatings.stream().filter(r -> r.getRateeId().equals(c.getArgument(0))).toList());
    }

    private Project project(ProjectStatus status, UUID owner, UUID... team) {
        Project p = new Project();
        ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(p, "ownerId", owner);
        ReflectionTestUtils.setField(p, "status", status);
        allProjects.add(p);
        for (UUID u : team) {
            ProjectMember m = new ProjectMember();
            ReflectionTestUtils.setField(m, "projectId", p.getId());
            ReflectionTestUtils.setField(m, "userId", u);
            ReflectionTestUtils.setField(m, "status", MemberStatus.ACCEPTED);
            allMembers.add(m);
        }
        return p;
    }

    private void task(LocalDate due, String doneAtKigaliIso) {
        ProjectTask t = mock(ProjectTask.class);
        when(t.getDoneById()).thenReturn(me);
        when(t.getStatus()).thenReturn(ProjectTask.Status.DONE);
        when(t.getDueOn()).thenReturn(due);
        when(t.getDoneAt()).thenReturn(Instant.parse(doneAtKigaliIso));
        allTasks.add(t);
    }

    private void rating(Project p, int rel, int con, int com, int del, Instant at) {
        TeammateRating r = mock(TeammateRating.class);
        when(r.getProjectId()).thenReturn(p.getId());
        when(r.getRateeId()).thenReturn(me);
        when(r.getReliability()).thenReturn(rel);
        when(r.getContribution()).thenReturn(con);
        when(r.getCommunication()).thenReturn(com);
        when(r.getDelivery()).thenReturn(del);
        when(r.getCreatedAt()).thenReturn(at);
        allRatings.add(r);
    }

    @Test
    void someoneNewHasAnEmptyRecord() {
        CollaborationRecord r = records.of(me);
        assertEquals(0, r.completedProjects());
        assertNull(r.onTimeRate());
        assertNull(r.recentRating());
        assertNull(r.strongest());
    }

    @Test
    void countsProjectsLeadershipAndPeopleWhoCameBack() {
        project(ProjectStatus.COMPLETED, me, me, ana, ben);
        project(ProjectStatus.COMPLETED, ana, ana, me);
        project(ProjectStatus.IN_PROGRESS, ben, ben, me);
        CollaborationRecord r = records.of(me);
        assertEquals(2, r.completedProjects());
        assertEquals(1, r.ledProjects());
        assertEquals(1, r.activeProjects());
        assertEquals(2, r.teammates());
        assertEquals(1, r.workedAgain(), "Ana finished two projects with them; Ben one");
    }

    @Test
    void onTimeUsesKigaliDaysAndNeedsThreeDatedTasks() {
        LocalDate due = LocalDate.of(2026, 12, 10);
        task(due, "2026-12-10T21:30:00Z"); // 23:30 in Kigali: on time
        task(due, "2026-12-10T22:30:00Z"); // 00:30 next day in Kigali: late
        assertNull(records.of(me).onTimeRate());
        task(due, "2026-12-09T08:00:00Z");
        task(null, "2026-12-09T08:00:00Z"); // no due date: counted as done, not in the rate
        CollaborationRecord r = records.of(me);
        assertEquals(4, r.tasksDone());
        assertEquals(3, r.datedTasks());
        assertEquals(0.67, r.onTimeRate());
    }

    @Test
    void trendComparesLatestTwoRatedProjectsWithEarlierOnes() {
        Instant t = Instant.parse("2026-06-01T00:00:00Z");
        Project a = project(ProjectStatus.COMPLETED, ana, ana, me);
        Project b = project(ProjectStatus.COMPLETED, ana, ana, me);
        rating(a, 3, 3, 3, 3, t);
        rating(b, 4, 4, 4, 4, t.plus(Duration.ofDays(30)));
        assertNull(records.of(me).recentRating());
        Project c = project(ProjectStatus.COMPLETED, ana, ana, me);
        rating(c, 5, 5, 5, 5, t.plus(Duration.ofDays(60)));
        CollaborationRecord r = records.of(me);
        assertEquals(4.5, r.recentRating());
        assertEquals(3.0, r.earlierRating());
    }

    @Test
    void strengthsAndGapsOnlyWhenTheyStandOut() {
        Project a = project(ProjectStatus.COMPLETED, ana, ana, me);
        Instant t = Instant.now();
        rating(a, 4, 4, 4, 4, t);
        rating(a, 4, 4, 4, 4, t);
        assertNull(records.of(me).strongest());
        rating(a, 5, 4, 3, 4, t);
        rating(a, 5, 4, 3, 4, t);
        CollaborationRecord r = records.of(me);
        assertEquals("reliability", r.strongest());
        assertEquals("communication", r.weakest());
    }
}

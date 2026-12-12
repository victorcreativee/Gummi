package com.gummi.project.service;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.Room;
import com.gummi.project.dto.RoomRequests;
import com.gummi.project.model.*;
import com.gummi.project.repository.ProjectMemberRepository;
import com.gummi.project.repository.ProjectRepository;
import com.gummi.project.repository.ProjectTaskRepository;
import com.gummi.project.repository.ProjectUpdateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/** A project's private room: the team's task board and updates. Only accepted teammates get in. */
@Service
public class TeamRoom {

    static final int MAX_OPEN_TASKS = 200;
    static final int UPDATES_PER_DAY = 40;

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final ProjectTaskRepository tasks;
    private final ProjectUpdateRepository updates;
    private final Notifier notifier;

    public TeamRoom(ProjectRepository projects, ProjectMemberRepository members, ProjectTaskRepository tasks,
                    ProjectUpdateRepository updates, Notifier notifier) {
        this.projects = projects;
        this.members = members;
        this.tasks = tasks;
        this.updates = updates;
        this.notifier = notifier;
    }

    public Room room(UUID projectId, Actor actor) {
        Project project = enter(projectId, actor);
        List<ProjectMember> team = team(projectId);
        List<ProjectTask> board = tasks.findByProjectIdOrderByCreatedAtAsc(projectId);

        Map<UUID, int[]> counts = new HashMap<>();
        for (ProjectTask t : board) {
            if (t.getStatus() == ProjectTask.Status.DONE && t.getDoneById() != null) {
                counts.computeIfAbsent(t.getDoneById(), k -> new int[2])[1]++;
            } else if (t.getStatus() != ProjectTask.Status.DONE && t.getAssigneeId() != null) {
                counts.computeIfAbsent(t.getAssigneeId(), k -> new int[2])[0]++;
            }
        }
        List<Room.Teammate> mates = team.stream()
                .sorted(Comparator.comparing((ProjectMember m) -> !m.getUserId().equals(project.getOwnerId()))
                        .thenComparing(m -> Optional.ofNullable(m.getJoinedAt()).orElse(Instant.EPOCH)))
                .map(m -> {
                    int[] c = counts.getOrDefault(m.getUserId(), new int[2]);
                    return new Room.Teammate(m.getUserId(), m.getName(), m.getTeamRole(),
                            m.getUserId().equals(project.getOwnerId()), c[0], c[1]);
                }).toList();

        return new Room(project.getId(), project.getTitle(), project.getStatus().name(), isOpen(project),
                actor.id().equals(project.getOwnerId()), mates, board, updates.findTop100ByProjectIdOrderByCreatedAtDesc(projectId));
    }

    @Transactional
    public ProjectTask addTask(UUID projectId, RoomRequests.Task request) {
        Project project = enterToChange(projectId, request.actor());
        if (tasks.countByProjectIdAndStatusNot(projectId, ProjectTask.Status.DONE) >= MAX_OPEN_TASKS) {
            throw new NotAllowedException("The board has " + MAX_OPEN_TASKS + " open tasks. Finish or remove some first.");
        }
        ProjectTask task = new ProjectTask(projectId, request.actorId(), request.actor().displayName());
        fill(task, project, request);
        return tasks.save(task);
    }

    @Transactional
    public ProjectTask editTask(UUID projectId, UUID taskId, RoomRequests.Task request) {
        Project project = enterToChange(projectId, request.actor());
        ProjectTask task = taskOf(projectId, taskId);
        fill(task, project, request);
        return tasks.save(task);
    }

    @Transactional
    public ProjectTask moveTask(UUID projectId, UUID taskId, RoomRequests.Move request) {
        enterToChange(projectId, request.actor());
        ProjectTask task = taskOf(projectId, taskId);
        task.move(request.status(), request.actorId());
        return tasks.save(task);
    }

    /** Whoever added it, or the lead. Finished work stays, since it's part of the team's record. */
    @Transactional
    public void removeTask(UUID projectId, UUID taskId, Actor actor) {
        Project project = enterToChange(projectId, actor);
        ProjectTask task = taskOf(projectId, taskId);
        if (!actor.id().equals(task.getCreatedById()) && !actor.id().equals(project.getOwnerId())) {
            throw new NotAllowedException("Only whoever added it, or the lead, can remove a task.");
        }
        if (task.getStatus() == ProjectTask.Status.DONE) {
            throw new NotAllowedException("Finished work stays on the board as the team's record.");
        }
        tasks.delete(task);
    }

    @Transactional
    public ProjectUpdate post(UUID projectId, RoomRequests.Post request) {
        enterToChange(projectId, request.actor());
        if (updates.countByProjectIdAndAuthorIdAndCreatedAtAfter(projectId, request.actorId(),
                Instant.now().minus(Duration.ofDays(1))) >= UPDATES_PER_DAY) {
            throw new NotAllowedException("That's a lot of updates for one day. Try again tomorrow.");
        }
        return updates.save(new ProjectUpdate(projectId, request.actorId(), request.actor().displayName(), request.body().trim()));
    }

    @Transactional
    public void removeUpdate(UUID projectId, UUID updateId, Actor actor) {
        Project project = enterToChange(projectId, actor);
        ProjectUpdate update = updates.findById(updateId).filter(u -> u.getProjectId().equals(projectId))
                .orElseThrow(() -> new NotFoundException("Update not found"));
        if (!actor.id().equals(update.getAuthorId()) && !actor.id().equals(project.getOwnerId())) {
            throw new NotAllowedException("Only whoever wrote it, or the lead, can remove an update.");
        }
        updates.delete(update);
    }

    private void fill(ProjectTask task, Project project, RoomRequests.Task request) {
        String detail = request.detail() == null || request.detail().isBlank() ? null : request.detail().trim();
        if (request.dueOn() != null && request.dueOn().isBefore(LocalDate.now().minusDays(1))
                && !request.dueOn().equals(task.getDueOn())) {
            throw new NotAllowedException("Pick a due date from today on.");
        }
        task.describe(request.title().trim(), detail, request.dueOn());

        UUID before = task.getAssigneeId();
        if (request.assigneeId() == null) {
            task.assign(null, null);
            return;
        }
        ProjectMember assignee = team(project.getId()).stream().filter(m -> m.getUserId().equals(request.assigneeId()))
                .findFirst().orElseThrow(() -> new NotAllowedException("Give tasks to people on the team."));
        task.assign(assignee.getUserId(), assignee.getName());
        if (!assignee.getUserId().equals(before) && !assignee.getUserId().equals(request.actorId())) {
            notifier.send(assignee.getUserId(), request.actor().displayName() + " gave you a task in “" + project.getTitle()
                    + "”: " + task.getTitle(), "/projects/" + project.getId() + "/room");
        }
    }

    private ProjectTask taskOf(UUID projectId, UUID taskId) {
        return tasks.findById(taskId).filter(t -> t.getProjectId().equals(projectId))
                .orElseThrow(() -> new NotFoundException("Task not found"));
    }

    private List<ProjectMember> team(UUID projectId) {
        return members.findByProjectIdAndStatus(projectId, MemberStatus.ACCEPTED);
    }

    /** Anyone outside the team gets "not found", so the room doesn't confirm what's in it. */
    private Project enter(UUID projectId, Actor actor) {
        Project project = projects.findById(projectId).orElseThrow(() -> new NotFoundException("Project not found"));
        boolean onTeam = actor != null && actor.id() != null && members.findByProjectIdAndUserId(projectId, actor.id())
                .filter(m -> m.getStatus() == MemberStatus.ACCEPTED).isPresent();
        if (!onTeam) throw new NotFoundException("Only the team can see this room.");
        return project;
    }

    private Project enterToChange(UUID projectId, Actor actor) {
        Project project = enter(projectId, actor);
        if (!isOpen(project)) {
            throw new NotAllowedException("This project is completed. Its room is kept as a record and can't change.");
        }
        return project;
    }

    private static boolean isOpen(Project project) {
        return project.getStatus() != ProjectStatus.COMPLETED;
    }
}

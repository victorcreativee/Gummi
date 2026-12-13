package com.gummi.project.controller;

import com.gummi.project.dto.*;
import com.gummi.project.model.Project;
import com.gummi.project.model.ProjectMember;
import com.gummi.project.model.ProjectStatus;
import com.gummi.project.service.ProjectService;
import com.gummi.project.service.TeamMatching;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final TeamMatching matching;
    private final com.gummi.project.service.CollaborationRecords records;

    public ProjectController(ProjectService projectService, TeamMatching matching,
                             com.gummi.project.service.CollaborationRecords records) {
        this.projectService = projectService;
        this.matching = matching;
        this.records = records;
    }

    /** Private to the caller: open teams that need what they've proven, and invites waiting for them. */
    @PostMapping("/matches")
    public TeamMatching.Matches matches(@Valid @RequestBody ActorRequest request) {
        return matching.matchesFor(request.actor());
    }

    /** For the lead only: proven people who fit the team. */
    @PostMapping("/{projectId}/suggestions")
    public TeamMatching.Suggestions suggestions(@PathVariable UUID projectId, @Valid @RequestBody ActorRequest request) {
        return matching.suggestionsFor(projectId, request.actor());
    }

    @PostMapping("/{projectId}/invites")
    public ProjectMember invite(@PathVariable UUID projectId, @Valid @RequestBody InviteRequest request) {
        return projectService.invite(projectId, request);
    }

    @PostMapping("/{projectId}/invite/answer")
    public ProjectMember answerInvite(@PathVariable UUID projectId, @Valid @RequestBody DecisionRequest request) {
        return projectService.answerInvite(projectId, request);
    }

    @GetMapping
    public List<Project> getProjects(@RequestParam(required = false) ProjectStatus status) {
        return projectService.getProjects(status);
    }

    @PostMapping
    public Project createProject(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.createProject(request);
    }

    @GetMapping("/user/{userId}")
    public List<Project> getUserProjects(@PathVariable UUID userId) {
        return projectService.getUserProjects(userId);
    }

    @GetMapping("/reputations")
    public Map<UUID, Reputation> getReputations() {
        return projectService.getReputations();
    }

    @GetMapping("/reputation/{userId}")
    public Reputation getReputation(@PathVariable UUID userId) {
        return projectService.getReputation(userId);
    }

    /** Public: how someone works with a team, in counts. */
    @GetMapping("/collaboration/{userId}")
    public com.gummi.project.dto.CollaborationRecord getCollaboration(@PathVariable UUID userId) {
        return records.of(userId);
    }

    @GetMapping("/{projectId}")
    public Project getProject(@PathVariable UUID projectId) {
        return projectService.getProject(projectId);
    }

    @PutMapping("/{projectId}")
    public Project updateProject(@PathVariable UUID projectId, @Valid @RequestBody UpdateProjectRequest request) {
        return projectService.updateProject(projectId, request);
    }

    /** A private read: the caller's own membership, so it's a POST carrying who they are. */
    @PostMapping("/{projectId}/membership")
    public ResponseEntity<ProjectMember> getMembership(@PathVariable UUID projectId, @Valid @RequestBody ActorRequest request) {
        return projectService.getMembership(projectId, request.actorId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @PostMapping("/{projectId}/leave")
    public ResponseEntity<Void> leave(@PathVariable UUID projectId, @Valid @RequestBody ActorRequest request) {
        projectService.leave(projectId, request.actor());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{projectId}/members/{memberId}/remove")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID projectId,
            @PathVariable UUID memberId,
            @Valid @RequestBody ActorRequest request
    ) {
        projectService.removeMember(projectId, memberId, request.actor());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{projectId}/members")
    public List<ProjectMember> getMembers(@PathVariable UUID projectId) {
        return projectService.getMembers(projectId);
    }

    @PostMapping("/{projectId}/requests")
    public ProjectMember requestToJoin(@PathVariable UUID projectId, @Valid @RequestBody JoinRequest request) {
        return projectService.requestToJoin(projectId, request);
    }

    @PostMapping("/{projectId}/requests/{memberId}/decision")
    public ProjectMember decide(
            @PathVariable UUID projectId,
            @PathVariable UUID memberId,
            @Valid @RequestBody DecisionRequest request
    ) {
        return projectService.decide(projectId, memberId, request);
    }

    @PostMapping("/{projectId}/status")
    public Project setStatus(@PathVariable UUID projectId, @Valid @RequestBody StatusRequest request) {
        return projectService.setStatus(projectId, request);
    }

    @GetMapping("/{projectId}/ratings")
    public List<RatingPair> getRatingProgress(@PathVariable UUID projectId) {
        return projectService.getRatingProgress(projectId);
    }

    @PostMapping("/{projectId}/ratings")
    public RatingPair rate(@PathVariable UUID projectId, @Valid @RequestBody RatingRequest request) {
        return projectService.rate(projectId, request);
    }
}

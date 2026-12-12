package com.gummi.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A person on a project's team, or asking to join it. */
@Entity
@Table(name = "project_members")
public class ProjectMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID projectId;

    private UUID userId;

    @Column(length = 120)
    private String name;

    /** Their GUMMI role: MEMBER, EXPERT or ORGANIZATION. */
    @Column(length = 20)
    private String userRole;

    /** What they do on this team, e.g. "Lead" or "UI Designer". */
    @Column(name = "role", length = 80)
    private String teamRole;

    @Column(length = 500)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MemberStatus status;

    private Instant requestedAt = Instant.now();

    /** When they were accepted onto the team. */
    private Instant joinedAt;

    public UUID getId() {
        return id;
    }

    public UUID getProjectId() {
        return projectId;
    }

    public void setProjectId(UUID projectId) {
        this.projectId = projectId;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUserRole() {
        return userRole;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }

    public String getTeamRole() {
        return teamRole;
    }

    public void setTeamRole(String teamRole) {
        this.teamRole = teamRole.trim();
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note == null || note.isBlank() ? null : note.trim();
    }

    public MemberStatus getStatus() {
        return status;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public void accept() {
        this.status = MemberStatus.ACCEPTED;
        this.joinedAt = Instant.now();
    }

    public void decline() {
        this.status = MemberStatus.DECLINED;
    }

    public void invite() {
        this.status = MemberStatus.INVITED;
    }

    public void request() {
        this.status = MemberStatus.REQUESTED;
    }

    /** Taken off the team by the lead; like a declined request, they can't ask again. */
    public void remove() {
        this.status = MemberStatus.DECLINED;
    }
}

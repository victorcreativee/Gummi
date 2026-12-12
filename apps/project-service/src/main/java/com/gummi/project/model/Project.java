package com.gummi.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 2000)
    private String description;

    /** Comma-separated roles the team still needs, e.g. "UI Designer, Backend Developer". */
    @Column(length = 255)
    private String neededRoles;

    private UUID ownerId;

    @Column(length = 120)
    private String ownerName;

    @Column(length = 20)
    private String ownerRole;

    @Enumerated(EnumType.STRING)
    private ProjectStatus status = ProjectStatus.LOOKING_FOR_MEMBERS;

    /** Careers the team needs, comma-separated (e.g. "CREATIVE_DESIGN,SOFTWARE_ENGINEERING"). Drives team matching. */
    @Column(length = 400)
    private String careers;

    @Column(nullable = false, columnDefinition = "integer not null default 6")
    private Integer teamSize = 6;

    private Instant createdAt = Instant.now();

    private Instant completedAt;

    /** Accepted members, filled in by the service for responses. */
    @Transient
    private int memberCount;

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description.trim();
    }

    public String getNeededRoles() {
        return neededRoles;
    }

    public void setNeededRoles(String neededRoles) {
        this.neededRoles = neededRoles == null || neededRoles.isBlank() ? null : neededRoles.trim();
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(UUID ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getOwnerRole() {
        return ownerRole;
    }

    public void setOwnerRole(String ownerRole) {
        this.ownerRole = ownerRole;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
        this.completedAt = status == ProjectStatus.COMPLETED ? Instant.now() : null;
    }

    public java.util.List<String> getCareers() {
        return careers == null || careers.isBlank() ? java.util.List.of() : java.util.List.of(careers.split(","));
    }

    public void setCareers(java.util.List<String> careers) {
        this.careers = careers == null || careers.isEmpty() ? null : String.join(",", careers);
    }

    public Integer getTeamSize() {
        return teamSize;
    }

    public void setTeamSize(Integer teamSize) {
        this.teamSize = teamSize;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public Project withMemberCount(int memberCount) {
        this.memberCount = memberCount;
        return this;
    }
}

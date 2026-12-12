package com.gummi.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A piece of work on a project's private board. Only the team sees it. */
@Entity
@Table(name = "project_tasks", indexes = @Index(columnList = "projectId"))
public class ProjectTask {

    public enum Status { TODO, DOING, DONE }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID projectId;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 1000)
    private String detail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status = Status.TODO;

    private UUID assigneeId;

    @Column(length = 120)
    private String assigneeName;

    private LocalDate dueOn;

    @Column(nullable = false)
    private UUID createdById;

    @Column(nullable = false, length = 120)
    private String createdByName;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    /** Who moved it to done, kept so the team's record survives reassignment. */
    private UUID doneById;

    private Instant doneAt;

    protected ProjectTask() {
    }

    public ProjectTask(UUID projectId, UUID createdById, String createdByName) {
        this.projectId = projectId;
        this.createdById = createdById;
        this.createdByName = createdByName;
    }

    public void describe(String title, String detail, LocalDate dueOn) {
        this.title = title;
        this.detail = detail;
        this.dueOn = dueOn;
    }

    public void assign(UUID assigneeId, String assigneeName) {
        this.assigneeId = assigneeId;
        this.assigneeName = assigneeId == null ? null : assigneeName;
    }

    public void move(Status status, UUID by) {
        if (status == Status.DONE && this.status != Status.DONE) {
            doneById = assigneeId != null ? assigneeId : by;
            doneAt = Instant.now();
        } else if (status != Status.DONE) {
            doneById = null;
            doneAt = null;
        }
        this.status = status;
    }

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public String getTitle() { return title; }
    public String getDetail() { return detail; }
    public Status getStatus() { return status; }
    public UUID getAssigneeId() { return assigneeId; }
    public String getAssigneeName() { return assigneeName; }
    public LocalDate getDueOn() { return dueOn; }
    public UUID getCreatedById() { return createdById; }
    public String getCreatedByName() { return createdByName; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getDoneById() { return doneById; }
    public Instant getDoneAt() { return doneAt; }
}

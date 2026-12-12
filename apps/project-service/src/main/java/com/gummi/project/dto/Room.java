package com.gummi.project.dto;

import com.gummi.project.model.ProjectTask;
import com.gummi.project.model.ProjectUpdate;

import java.util.List;
import java.util.UUID;

/**
 * A project's private room, as one teammate sees it.
 * open: false once the project is completed; the room stays as a record but can't change.
 */
public record Room(UUID projectId, String title, String status, boolean open, boolean lead,
                   List<Teammate> team, List<ProjectTask> tasks, List<ProjectUpdate> updates) {

    /** done: tasks they finished on this project. */
    public record Teammate(UUID userId, String name, String teamRole, boolean lead, int open, int done) {
    }
}

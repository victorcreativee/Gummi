package com.gummi.project.controller;

import com.gummi.project.dto.ActorRequest;
import com.gummi.project.dto.Room;
import com.gummi.project.dto.RoomRequests;
import com.gummi.project.model.ProjectTask;
import com.gummi.project.model.ProjectUpdate;
import com.gummi.project.service.TeamRoom;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** A project's private room. Every route is POST because only the team may read it. */
@RestController
@RequestMapping("/api/projects/{projectId}/room")
public class TeamRoomController {

    private final TeamRoom room;

    public TeamRoomController(TeamRoom room) {
        this.room = room;
    }

    @PostMapping
    public Room view(@PathVariable UUID projectId, @Valid @RequestBody ActorRequest request) {
        return room.room(projectId, request.actor());
    }

    @PostMapping("/tasks")
    public ProjectTask addTask(@PathVariable UUID projectId, @Valid @RequestBody RoomRequests.Task request) {
        return room.addTask(projectId, request);
    }

    @PostMapping("/tasks/{taskId}")
    public ProjectTask editTask(@PathVariable UUID projectId, @PathVariable UUID taskId, @Valid @RequestBody RoomRequests.Task request) {
        return room.editTask(projectId, taskId, request);
    }

    @PostMapping("/tasks/{taskId}/move")
    public ProjectTask moveTask(@PathVariable UUID projectId, @PathVariable UUID taskId, @Valid @RequestBody RoomRequests.Move request) {
        return room.moveTask(projectId, taskId, request);
    }

    @PostMapping("/tasks/{taskId}/remove")
    public Map<String, Boolean> removeTask(@PathVariable UUID projectId, @PathVariable UUID taskId, @Valid @RequestBody ActorRequest request) {
        room.removeTask(projectId, taskId, request.actor());
        return Map.of("removed", true);
    }

    @PostMapping("/updates")
    public ProjectUpdate post(@PathVariable UUID projectId, @Valid @RequestBody RoomRequests.Post request) {
        return room.post(projectId, request);
    }

    @PostMapping("/updates/{updateId}/remove")
    public Map<String, Boolean> removeUpdate(@PathVariable UUID projectId, @PathVariable UUID updateId, @Valid @RequestBody ActorRequest request) {
        room.removeUpdate(projectId, updateId, request.actor());
        return Map.of("removed", true);
    }
}

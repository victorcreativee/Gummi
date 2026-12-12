package com.gummi.learning.controller;

import com.gummi.learning.dto.ActorRequest;
import com.gummi.learning.dto.PathRequest;
import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.LearningPath;
import com.gummi.learning.service.PathService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/learn/paths")
public class PathController {

    private final PathService paths;

    public PathController(PathService paths) {
        this.paths = paths;
    }

    @GetMapping
    public List<LearningPath> list(@RequestParam(required = false) CareerCategory career) {
        return paths.published(career);
    }

    @GetMapping("/{pathId}")
    public PathService.PathView view(@PathVariable UUID pathId) {
        return paths.view(pathId);
    }

    @PostMapping
    public PathService.PathView create(@Valid @RequestBody PathRequest request) {
        return paths.create(request);
    }

    @PutMapping("/{pathId}")
    public PathService.PathView update(@PathVariable UUID pathId, @Valid @RequestBody PathRequest request) {
        return paths.update(pathId, request);
    }

    /** Private: the caller's paths, suggestions for their fields, and paths they made. */
    @PostMapping("/mine")
    public PathService.Mine mine(@RequestBody Map<String, Object> body) {
        ActorRequest actor = actorOf(body);
        Object hint = body.get("career");
        CareerCategory career = null;
        if (hint != null && !hint.toString().isBlank()) {
            try {
                career = CareerCategory.valueOf(hint.toString());
            } catch (IllegalArgumentException ignored) {
                // An unknown hint just means no hint.
            }
        }
        return paths.mine(actor.actor(), career);
    }

    @PostMapping("/{pathId}/progress")
    public PathService.Progress progress(@PathVariable UUID pathId, @Valid @RequestBody ActorRequest request) {
        return paths.progress(pathId, request.actorId());
    }

    @PostMapping("/{pathId}/publish")
    public LearningPath publish(@PathVariable UUID pathId, @RequestBody Map<String, Object> body) {
        return paths.publish(pathId, actorOf(body).actor(), Boolean.TRUE.equals(body.get("publish")));
    }

    @PostMapping("/{pathId}/follow")
    public PathService.Progress follow(@PathVariable UUID pathId, @Valid @RequestBody ActorRequest request) {
        return paths.follow(pathId, request.actor());
    }

    @PostMapping("/{pathId}/unfollow")
    public ResponseEntity<Void> unfollow(@PathVariable UUID pathId, @Valid @RequestBody ActorRequest request) {
        paths.unfollow(pathId, request.actor());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{pathId}/steps/{stepId}/proof")
    public PathService.Progress linkProof(@PathVariable UUID pathId, @PathVariable UUID stepId, @RequestBody Map<String, Object> body) {
        Object proofId = body.get("proofId");
        if (proofId == null) throw new com.gummi.learning.service.NotAllowedException("Choose a proof.");
        return paths.linkProof(pathId, stepId, UUID.fromString(proofId.toString()), actorOf(body).actor());
    }

    private static ActorRequest actorOf(Map<String, Object> body) {
        Object id = body.get("actorId");
        if (id == null) throw new com.gummi.learning.service.NotAllowedException("Log in again.");
        return new ActorRequest(UUID.fromString(id.toString()), (String) body.get("actorName"), (String) body.get("actorRole"));
    }
}

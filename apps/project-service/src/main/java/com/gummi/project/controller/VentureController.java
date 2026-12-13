package com.gummi.project.controller;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.ActorRequest;
import com.gummi.project.dto.ScoutRequests;
import com.gummi.project.dto.VentureRequest;
import com.gummi.project.model.Project;
import com.gummi.project.model.VentureInterest;
import com.gummi.project.model.VentureMember;
import com.gummi.project.service.NotAllowedException;
import com.gummi.project.service.VentureScout;
import com.gummi.project.service.VentureService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ventures")
public class VentureController {

    private final VentureService ventures;
    private final VentureScout scout;

    public VentureController(VentureService ventures, VentureScout scout) {
        this.ventures = ventures;
        this.scout = scout;
    }

    @GetMapping
    public List<VentureService.VentureCard> list(@RequestParam(required = false) String career,
                                                 @RequestParam(required = false, defaultValue = "false") boolean funding,
                                                 @RequestParam(required = false) String sort) {
        return ventures.list(career, funding, sort);
    }

    @GetMapping("/{ventureId}")
    public VentureService.VentureCard get(@PathVariable UUID ventureId) {
        return ventures.get(ventureId);
    }

    @PostMapping
    public VentureService.VentureCard launch(@Valid @RequestBody VentureRequest request) {
        return ventures.launch(request);
    }

    @PutMapping("/{ventureId}")
    public VentureService.VentureCard update(@PathVariable UUID ventureId, @Valid @RequestBody VentureRequest request) {
        var before = ventures.get(ventureId).venture().getStage();
        var card = ventures.update(ventureId, request);
        scout.stageChanged(ventureId, before);
        return card;
    }

    /** Private reads carry who is asking, so they're POSTs. */
    @PostMapping("/launchable")
    public List<Project> launchable(@Valid @RequestBody ActorRequest request) {
        return ventures.launchable(request.actor());
    }

    @PostMapping("/mine")
    public List<VentureService.VentureCard> mine(@Valid @RequestBody ActorRequest request) {
        return ventures.mine(request.actor());
    }

    @PostMapping("/{ventureId}/private")
    public VentureService.PrivateView privateView(@PathVariable UUID ventureId, @Valid @RequestBody ActorRequest request) {
        return ventures.privateView(ventureId, request.actor());
    }

    @PostMapping("/{ventureId}/founders/invite")
    public VentureMember invite(@PathVariable UUID ventureId, @RequestBody Map<String, Object> body) {
        Object userId = body.get("userId");
        if (userId == null) throw new NotAllowedException("Choose who to invite.");
        return ventures.invite(ventureId, UUID.fromString(userId.toString()), (String) body.get("role"), actor(body));
    }

    @PostMapping("/{ventureId}/founders/answer")
    public VentureMember answer(@PathVariable UUID ventureId, @RequestBody Map<String, Object> body) {
        return ventures.answer(ventureId, Boolean.TRUE.equals(body.get("accept")), actor(body));
    }

    @PostMapping("/{ventureId}/founders/{userId}/remove")
    public ResponseEntity<Void> remove(@PathVariable UUID ventureId, @PathVariable UUID userId, @Valid @RequestBody ActorRequest request) {
        ventures.removeFounder(ventureId, userId, request.actor());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{ventureId}/interest")
    public VentureInterest interest(@PathVariable UUID ventureId, @RequestBody Map<String, Object> body) {
        VentureInterest.Kind kind;
        try {
            kind = VentureInterest.Kind.valueOf(String.valueOf(body.get("kind")));
        } catch (IllegalArgumentException e) {
            throw new NotAllowedException("Say how you'd like to help.");
        }
        return ventures.express(ventureId, kind, (String) body.get("note"), actor(body));
    }

    private static Actor actor(Map<String, Object> body) {
        Object id = body.get("actorId");
        if (id == null) throw new NotAllowedException("Log in again.");
        return new Actor(UUID.fromString(id.toString()), (String) body.get("actorName"), (String) body.get("actorRole"));
    }

    // ---- Scouting: progress updates and watching ----

    @GetMapping("/{ventureId}/updates")
    public List<com.gummi.project.model.VentureUpdate> updates(@PathVariable UUID ventureId) {
        return scout.updates(ventureId);
    }

    @PostMapping("/{ventureId}/updates")
    public com.gummi.project.model.VentureUpdate postUpdate(@PathVariable UUID ventureId, @Valid @RequestBody ScoutRequests.Update request) {
        return scout.post(ventureId, request);
    }

    @PostMapping("/{ventureId}/updates/{updateId}/remove")
    public java.util.Map<String, Boolean> removeUpdate(@PathVariable UUID ventureId, @PathVariable UUID updateId,
                                                       @Valid @RequestBody ActorRequest request) {
        scout.remove(ventureId, updateId, request.actor());
        return java.util.Map.of("removed", true);
    }

    @PostMapping("/{ventureId}/watch")
    public VentureScout.WatchStatus watch(@PathVariable UUID ventureId, @Valid @RequestBody ScoutRequests.Watch request) {
        return scout.watch(ventureId, request);
    }

    @PostMapping("/{ventureId}/watch/status")
    public VentureScout.WatchStatus watchStatus(@PathVariable UUID ventureId, @Valid @RequestBody ActorRequest request) {
        return scout.status(ventureId, request.actor());
    }

    @PostMapping("/watching")
    public List<VentureScout.Watched> watching(@Valid @RequestBody ActorRequest request) {
        return scout.watching(request.actor());
    }
}

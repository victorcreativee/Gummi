package com.gummi.learning.controller;

import com.gummi.learning.dto.ActorRequest;
import com.gummi.learning.dto.CreateSessionRequest;
import com.gummi.learning.dto.SessionAccess;
import com.gummi.learning.dto.UpdateSessionRequest;
import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.LearningSession;
import com.gummi.learning.model.Seat;
import com.gummi.learning.service.LearningService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/learn")
public class LearningController {

    private final LearningService learningService;

    public LearningController(LearningService learningService) {
        this.learningService = learningService;
    }

    @GetMapping("/sessions")
    public List<LearningSession> getSessions(
            @RequestParam(required = false) CareerCategory category,
            @RequestParam(required = false) UUID hostId
    ) {
        return learningService.getSessions(category, hostId);
    }

    @PostMapping("/sessions")
    public LearningSession createSession(@Valid @RequestBody CreateSessionRequest request) {
        return learningService.createSession(request);
    }

    @GetMapping("/sessions/{sessionId}")
    public LearningSession getSession(@PathVariable UUID sessionId) {
        return learningService.getSession(sessionId);
    }

    @PutMapping("/sessions/{sessionId}")
    public LearningSession updateSession(@PathVariable UUID sessionId, @Valid @RequestBody UpdateSessionRequest request) {
        return learningService.updateSession(sessionId, request);
    }

    @GetMapping("/sessions/{sessionId}/seats")
    public List<Seat> getSeats(@PathVariable UUID sessionId) {
        return learningService.getSeats(sessionId);
    }

    @GetMapping("/user/{userId}")
    public List<LearningSession> getUserSessions(@PathVariable UUID userId) {
        return learningService.getUserSessions(userId);
    }

    @PostMapping("/sessions/{sessionId}/seats")
    public Seat reserveSeat(@PathVariable UUID sessionId, @Valid @RequestBody ActorRequest request) {
        return learningService.reserveSeat(sessionId, request.actor());
    }

    @PostMapping("/sessions/{sessionId}/seats/release")
    public Map<String, Object> releaseSeat(@PathVariable UUID sessionId, @Valid @RequestBody ActorRequest request) {
        learningService.releaseSeat(sessionId, request.actor());
        return Map.of("success", true);
    }

    /** A POST so the gateway checks the token: the link is for the host and seat holders only. */
    @PostMapping("/sessions/{sessionId}/access")
    public SessionAccess getAccess(@PathVariable UUID sessionId, @Valid @RequestBody ActorRequest request) {
        return learningService.getAccess(sessionId, request.actor());
    }

    @PostMapping("/sessions/{sessionId}/cancel")
    public LearningSession cancelSession(@PathVariable UUID sessionId, @Valid @RequestBody ActorRequest request) {
        return learningService.cancelSession(sessionId, request.actor());
    }
}

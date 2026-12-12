package com.gummi.learning.controller;

import com.gummi.learning.dto.ActorRequest;
import com.gummi.learning.dto.AfterSession;
import com.gummi.learning.dto.TeachingRecord;
import com.gummi.learning.dto.TeachingRequests;
import com.gummi.learning.service.TeachingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/learn")
public class TeachingController {

    private final TeachingService teaching;

    public TeachingController(TeachingService teaching) {
        this.teaching = teaching;
    }

    /** Private to the host and seat holders, so POST. */
    @PostMapping("/sessions/{sessionId}/after")
    public AfterSession after(@PathVariable UUID sessionId, @Valid @RequestBody ActorRequest request) {
        return teaching.after(sessionId, request.actor());
    }

    @PostMapping("/sessions/{sessionId}/feedback")
    public AfterSession rate(@PathVariable UUID sessionId, @Valid @RequestBody TeachingRequests.Feedback request) {
        return teaching.rate(sessionId, request);
    }

    @PostMapping("/sessions/{sessionId}/follow-up")
    public AfterSession followUp(@PathVariable UUID sessionId, @Valid @RequestBody TeachingRequests.FollowUp request) {
        return teaching.followUp(sessionId, request);
    }

    /** Public, like a profile. */
    @GetMapping("/hosts/{hostId}/record")
    public TeachingRecord record(@PathVariable UUID hostId) {
        return teaching.record(hostId);
    }
}

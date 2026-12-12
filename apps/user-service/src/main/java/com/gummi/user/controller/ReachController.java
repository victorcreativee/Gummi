package com.gummi.user.controller;

import com.gummi.user.dto.NotificationActor;
import com.gummi.user.dto.Reach;
import com.gummi.user.dto.ViewRequest;
import com.gummi.user.service.ReachService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Both POST: views need a signed-in viewer, and reach is private to its owner. */
@RestController
@RequestMapping("/api/reach")
public class ReachController {

    private final ReachService reach;

    public ReachController(ReachService reach) {
        this.reach = reach;
    }

    @PostMapping("/views")
    public ResponseEntity<Void> view(@Valid @RequestBody ViewRequest request) {
        reach.record(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/mine")
    public Reach mine(@Valid @RequestBody NotificationActor actor) {
        return reach.reach(actor.userId());
    }
}

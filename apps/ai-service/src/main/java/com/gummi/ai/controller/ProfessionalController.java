package com.gummi.ai.controller;

import com.gummi.ai.dto.ActorRequest;
import com.gummi.ai.dto.ProfessionalRequest;
import com.gummi.ai.dto.ProfessionalStanding;
import com.gummi.ai.dto.SkillTestView;
import com.gummi.ai.dto.StepRequest;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.service.ProfessionalEvaluationService;
import com.gummi.ai.service.ProfessionalStepsService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai/professional")
public class ProfessionalController {

    private final ProfessionalEvaluationService service;
    private final ProfessionalStepsService steps;

    public ProfessionalController(ProfessionalEvaluationService service, ProfessionalStepsService steps) {
        this.service = service;
        this.steps = steps;
    }

    /** Public, and what the other services ask before opening a door. */
    @GetMapping("/{userId}")
    public List<CareerCategory> careers(@PathVariable UUID userId) {
        return service.careersOf(userId);
    }

    /** POSTs so the gateway checks the token: feedback and codes are private to their owner. */
    @PostMapping("/mine")
    public ProfessionalStanding mine(@Valid @RequestBody ActorRequest actor) {
        return standing(actor.userId());
    }

    @PostMapping("/evaluation")
    public ProfessionalStanding request(@Valid @RequestBody ProfessionalRequest request) {
        service.request(request.userId(), request.career());
        return standing(request.userId());
    }

    @PostMapping("/ownership/start")
    public ProfessionalStanding startOwnership(@Valid @RequestBody StepRequest request) {
        steps.startOwnership(request);
        return standing(request.userId());
    }

    @PostMapping("/ownership/check")
    public ProfessionalStanding checkOwnership(@Valid @RequestBody StepRequest request) {
        steps.checkOwnership(request);
        return standing(request.userId());
    }

    @PostMapping("/test/start")
    public SkillTestView startTest(@Valid @RequestBody StepRequest request) {
        return steps.startTest(request);
    }

    @PostMapping("/test/submit")
    public ProfessionalStanding submitTest(@Valid @RequestBody StepRequest request) {
        steps.submitTest(request);
        return standing(request.userId());
    }

    private ProfessionalStanding standing(UUID userId) {
        return service.standing(userId, steps::testTryAgainFrom);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

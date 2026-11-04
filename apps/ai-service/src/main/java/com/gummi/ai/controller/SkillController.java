package com.gummi.ai.controller;

import com.gummi.ai.dto.ActorRequest;
import com.gummi.ai.dto.MySkillEvaluation;
import com.gummi.ai.dto.SkillReport;
import com.gummi.ai.service.SkillEvaluationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai/skills")
public class SkillController {

    private final SkillEvaluationService skillEvaluationService;

    public SkillController(SkillEvaluationService skillEvaluationService) {
        this.skillEvaluationService = skillEvaluationService;
    }

    /** Public: it only restates public skills, proofs and reviews. */
    @GetMapping("/{userId}")
    public SkillReport report(@PathVariable UUID userId) {
        return skillEvaluationService.report(userId);
    }

    /** POSTs so the gateway checks the token: the AI's view is private to its owner. */
    @PostMapping("/evaluation/mine")
    public MySkillEvaluation mine(@Valid @RequestBody ActorRequest actor) {
        return skillEvaluationService.mine(actor.userId());
    }

    @PostMapping("/evaluation")
    public MySkillEvaluation request(@Valid @RequestBody ActorRequest actor) {
        return skillEvaluationService.request(actor.userId());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

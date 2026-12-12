package com.gummi.ai.controller;

import com.gummi.ai.dto.EvaluatorOverview;
import com.gummi.ai.dto.TrainingView;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.service.EvaluatorAdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Service to service: only the gateway's admin routes reach these, after checking for an admin. */
@RestController
@RequestMapping("/internal/admin")
public class AdminController {

    private final EvaluatorAdminService service;

    public AdminController(EvaluatorAdminService service) {
        this.service = service;
    }

    @PostMapping("/evaluator")
    public EvaluatorOverview overview() {
        return service.overview();
    }

    @PostMapping("/professional/revoke")
    public Map<String, Object> revoke(@RequestBody Map<String, String> body) {
        service.revoke(UUID.fromString(body.get("userId")), CareerCategory.valueOf(body.get("career")), body.get("reason"));
        return Map.of("success", true);
    }

    @PostMapping("/questions")
    public List<TrainingView.Question> questions(@RequestBody Map<String, String> body) {
        return service.questions(CareerCategory.valueOf(body.get("career")));
    }

    @PostMapping("/questions/{questionId}/retire")
    public Map<String, Object> retire(@PathVariable UUID questionId) {
        service.retire(questionId);
        return Map.of("success", true);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

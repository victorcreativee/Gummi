package com.gummi.ai.controller;

import com.gummi.ai.dto.TrainingRequest;
import com.gummi.ai.dto.TrainingView;
import com.gummi.ai.service.EvaluatorTrainingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/training")
public class TrainingController {

    private final EvaluatorTrainingService service;

    public TrainingController(EvaluatorTrainingService service) {
        this.service = service;
    }

    @PostMapping("/view")
    public TrainingView view(@Valid @RequestBody TrainingRequest request) {
        return service.view(request);
    }

    @PostMapping("/label")
    public TrainingView label(@Valid @RequestBody TrainingRequest request) {
        return service.label(request);
    }

    @PostMapping("/train")
    public TrainingView train(@Valid @RequestBody TrainingRequest request) {
        return service.train(request);
    }

    @PostMapping("/questions")
    public TrainingView addQuestion(@Valid @RequestBody TrainingRequest request) {
        return service.addQuestion(request);
    }

    @PostMapping("/questions/retire")
    public TrainingView retireQuestion(@Valid @RequestBody TrainingRequest request) {
        return service.retireQuestion(request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

package com.gummi.ai.controller;

import com.gummi.ai.dto.ActorRequest;
import com.gummi.ai.dto.ExpertPath;
import com.gummi.ai.dto.ExpertRequest;
import com.gummi.ai.service.ExpertService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/expert")
public class ExpertController {

    private final ExpertService service;

    public ExpertController(ExpertService service) {
        this.service = service;
    }

    @PostMapping("/path")
    public ExpertPath path(@Valid @RequestBody ActorRequest actor) {
        return service.path(actor.userId());
    }

    @PostMapping("/claim")
    public Map<String, Object> claim(@Valid @RequestBody ExpertRequest request) {
        return service.claim(request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

package com.gummi.ai.controller;

import com.gummi.ai.model.ProofAssessment;
import com.gummi.ai.service.AssessmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/ai/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    /** Called by the proof service when a proof is created. */
    @PostMapping("/{proofId}")
    public ProofAssessment request(@PathVariable UUID proofId) {
        return assessmentService.request(proofId);
    }

    @GetMapping("/{proofId}")
    public ResponseEntity<ProofAssessment> get(@PathVariable UUID proofId) {
        return assessmentService.get(proofId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}

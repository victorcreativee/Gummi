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

    /** Called by the proof service when a proof is created, and with refresh=true when it's edited. */
    @PostMapping("/{proofId}")
    public ProofAssessment request(@PathVariable UUID proofId, @RequestParam(defaultValue = "false") boolean refresh) {
        return assessmentService.request(proofId, refresh);
    }

    @GetMapping("/{proofId}")
    public ResponseEntity<ProofAssessment> get(@PathVariable UUID proofId) {
        return assessmentService.get(proofId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}

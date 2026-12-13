package com.gummi.ai.controller;

import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** For the admin pulse only: when things happened, never who. The gateway has no public route to /internal. */
@RestController
public class InternalPulseController {

    private final ProfessionalEvaluationRepository evaluations;

    public InternalPulseController(ProfessionalEvaluationRepository evaluations) {
        this.evaluations = evaluations;
    }

    @GetMapping("/internal/pulse")
    public Map<String, List<Instant>> pulse(@RequestParam Instant since) {
        Map<String, List<Instant>> times = new LinkedHashMap<>();
        times.put("professionals", evaluations.professionalSince(since));
        return times;
    }
}

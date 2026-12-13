package com.gummi.ai.controller;

import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ExpertCareer;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.repository.ExpertCareerRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.*;

/**
 * Who is a Professional (and who is an Expert) in some careers. Service to service only: the
 * gateway has no route here. Team matching uses it to know who can be suggested for a team.
 */
@RestController
public class ProfessionalListController {

    private final ProfessionalEvaluationRepository evaluations;
    private final ExpertCareerRepository experts;

    public ProfessionalListController(ProfessionalEvaluationRepository evaluations, ExpertCareerRepository experts) {
        this.evaluations = evaluations;
        this.experts = experts;
    }

    public record Standing(UUID userId, CareerCategory career, boolean expert, Instant professionalAt) {
    }

    /** Public: everyone's Professional fields, as each profile already shows them. For talent search. */
    @GetMapping("/api/ai/professionals")
    public List<Standing> everyone() {
        return professionals(Arrays.asList(CareerCategory.values()));
    }

    /** Public: one person's Professional fields, with when each was earned. For their verified record. */
    @GetMapping("/api/ai/professionals/{userId}")
    public List<Standing> of(@org.springframework.web.bind.annotation.PathVariable UUID userId) {
        Set<CareerCategory> expertIn = new HashSet<>();
        for (ExpertCareer e : experts.findByUserId(userId)) expertIn.add(e.getCareer());
        return evaluations.findByUserId(userId).stream()
                .filter(ProfessionalEvaluation::isProfessional)
                .map(p -> new Standing(userId, p.getCareer(), expertIn.contains(p.getCareer()), p.getProfessionalAt()))
                .sorted(java.util.Comparator.comparing(Standing::professionalAt,
                        java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
                .toList();
    }

    @GetMapping("/internal/professionals")
    public List<Standing> professionals(@RequestParam List<CareerCategory> careers) {
        if (careers.isEmpty()) return List.of();
        Set<String> expertKeys = new HashSet<>();
        for (ExpertCareer e : experts.findByCareerIn(careers)) expertKeys.add(e.getUserId() + ":" + e.getCareer());
        return evaluations.findByCareerIn(careers).stream()
                .filter(ProfessionalEvaluation::isProfessional)
                .map(p -> new Standing(p.getUserId(), p.getCareer(), expertKeys.contains(p.getUserId() + ":" + p.getCareer()),
                        p.getProfessionalAt()))
                .toList();
    }
}

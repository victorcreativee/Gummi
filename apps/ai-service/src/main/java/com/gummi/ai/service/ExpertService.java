package com.gummi.ai.service;

import com.gummi.ai.dto.ExpertPath;
import com.gummi.ai.dto.ExpertRequest;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ExpertCareer;
import com.gummi.ai.model.ProfessionalEvaluation;
import com.gummi.ai.repository.ExpertCareerRepository;
import com.gummi.ai.repository.ProfessionalEvaluationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Expert status is earned, never granted: nobody can hand it out, so Gummi can begin with no
 * Experts at all. The rule asks for what an Expert's judgement rests on: time at the standard,
 * work others verified, respect from people qualified to judge it, and being good to work with.
 */
@Service
public class ExpertService {

    static final int DAYS_AS_PROFESSIONAL = 30;
    static final int VERIFIED_PROOFS = 3;
    /** Counting only qualified reviewers stops a few throwaway accounts from making an Expert. */
    static final int QUALIFIED_REVIEWERS = 3;
    static final int TEAMMATE_RATINGS = 2;
    static final double TEAMMATE_SCORE = 4.0;

    private final ProfessionalEvaluationRepository evaluations;
    private final ExpertCareerRepository experts;
    private final ProfessionalEvaluationService professional;
    private final EvidenceClient evidence;

    public ExpertService(
            ProfessionalEvaluationRepository evaluations,
            ExpertCareerRepository experts,
            ProfessionalEvaluationService professional,
            EvidenceClient evidence
    ) {
        this.evaluations = evaluations;
        this.experts = experts;
        this.professional = professional;
        this.evidence = evidence;
    }

    public ExpertPath path(UUID userId) {
        return new ExpertPath(evaluations.findByUserId(userId).stream()
                .filter(ProfessionalEvaluation::isProfessional)
                .map(this::careerPath)
                .toList());
    }

    /** The checks run again here: the page only ever shows what the rule says. */
    @Transactional
    public Map<String, Object> claim(ExpertRequest request) {
        if (!"MEMBER".equals(request.role())) {
            throw new IllegalArgumentException("Expert status is for Members who've earned it.");
        }
        ProfessionalEvaluation evaluation = evaluations.findByUserIdAndCareer(request.userId(), request.career())
                .filter(ProfessionalEvaluation::isProfessional)
                .orElseThrow(() -> new IllegalArgumentException("Become a Professional in this career first."));
        if (!careerPath(evaluation).ready()) {
            throw new IllegalArgumentException("You haven't met the rule for Expert yet.");
        }
        experts.save(new ExpertCareer(request.userId(), request.career()));
        return evidence.promoteToExpert(request.userId());
    }

    private ExpertPath.Career careerPath(ProfessionalEvaluation evaluation) {
        UUID userId = evaluation.getUserId();
        CareerCategory career = evaluation.getCareer();
        List<Map<String, Object>> work = professional.workOf(evaluation);

        long days = evaluation.getProfessionalAt() == null ? 0
                : Duration.between(evaluation.getProfessionalAt(), Instant.now()).toDays();
        long verified = work.stream().filter(p -> "VERIFIED".equals(p.get("reviewStatus"))).count();
        int reviewers = qualifiedReviewers(userId, career, work);
        Map<String, Object> reputation = evidence.reputation(userId);
        int ratings = reputation.get("ratingCount") instanceof Number n ? n.intValue() : 0;
        Double score = reputation.get("overall") instanceof Number n ? n.doubleValue() : null;

        List<ExpertPath.Requirement> requirements = List.of(
                new ExpertPath.Requirement(DAYS_AS_PROFESSIONAL + " days as a Professional", days + " so far", days >= DAYS_AS_PROFESSIONAL),
                new ExpertPath.Requirement(VERIFIED_PROOFS + " verified proofs in this career", verified + " so far", verified >= VERIFIED_PROOFS),
                new ExpertPath.Requirement("Reviews from " + QUALIFIED_REVIEWERS + " different Professionals or Experts in this career",
                        reviewers + " so far", reviewers >= QUALIFIED_REVIEWERS),
                new ExpertPath.Requirement(TEAMMATE_SCORE + "+ from at least " + TEAMMATE_RATINGS + " teammates on finished projects",
                        score == null ? "No ratings yet" : String.format("%.1f from %d", score, ratings),
                        ratings >= TEAMMATE_RATINGS && score != null && score >= TEAMMATE_SCORE)
        );
        return new ExpertPath.Career(career, requirements.stream().allMatch(ExpertPath.Requirement::met), requirements);
    }

    private int qualifiedReviewers(UUID userId, CareerCategory career, List<Map<String, Object>> work) {
        Set<String> qualified = new HashSet<>();
        for (Map<String, Object> proof : work) {
            for (Map<String, Object> review : new ArrayList<>(evidence.reviews(proof.get("id")))) {
                String reviewer = String.valueOf(review.get("reviewerId"));
                if (!reviewer.equals(userId.toString()) && isQualified(reviewer, String.valueOf(review.get("reviewerRole")), career)) {
                    qualified.add(reviewer);
                }
            }
        }
        return qualified.size();
    }

    private boolean isQualified(String reviewerId, String role, CareerCategory career) {
        if ("EXPERT".equals(role)) return true;
        return evaluations.findByUserIdAndCareer(UUID.fromString(reviewerId), career)
                .map(ProfessionalEvaluation::isProfessional)
                .orElse(false);
    }
}

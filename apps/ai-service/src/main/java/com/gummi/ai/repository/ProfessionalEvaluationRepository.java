package com.gummi.ai.repository;

import com.gummi.ai.model.AssessmentStatus;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ProfessionalEvaluation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProfessionalEvaluationRepository extends JpaRepository<ProfessionalEvaluation, UUID> {

    List<ProfessionalEvaluation> findByUserId(UUID userId);

    List<ProfessionalEvaluation> findByCareerIn(java.util.Collection<CareerCategory> careers);

    Optional<ProfessionalEvaluation> findByUserIdAndCareer(UUID userId, CareerCategory career);

    List<ProfessionalEvaluation> findTop100ByStatusOrderByCompletedAtDesc(AssessmentStatus status);

    List<ProfessionalEvaluation> findByStatus(AssessmentStatus status);

    /** Finished evaluations in a career this Expert hasn't judged, oldest first, never their own. */
    @Query("""
            select e from ProfessionalEvaluation e
            where e.career = :career and e.status = :status and e.userId <> :expertId
              and e.id not in (select l.evaluationId from EvaluatorLabel l where l.expertId = :expertId)
            order by e.completedAt asc
            """)
    List<ProfessionalEvaluation> findToJudge(CareerCategory career, AssessmentStatus status, UUID expertId, Pageable page);

    @org.springframework.data.jpa.repository.Query("select e.professionalAt from ProfessionalEvaluation e where e.professionalAt >= :since")
    java.util.List<java.time.Instant> professionalSince(@org.springframework.data.repository.query.Param("since") java.time.Instant since);

}

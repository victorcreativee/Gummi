package com.gummi.proof.repository;

import com.gummi.proof.model.ProofSubmission;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ProofSubmissionRepository extends JpaRepository<ProofSubmission, UUID> {
    List<ProofSubmission> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<ProofSubmission> findByDuplicateOfProofIdIsNotNullAndRemovedFalseOrderByCreatedAtAsc();

    List<ProofSubmission> findByUserIdInAndRemovedFalse(java.util.Collection<UUID> userIds);

    /** Strongest work first; ties go to whoever submitted earlier. */
    List<ProofSubmission> findByChallengeIdOrderByVerificationScoreDescCreatedAtAsc(UUID challengeId);

    boolean existsByChallengeIdAndUserId(UUID challengeId, UUID userId);

    /** userId, proofs, verified proofs: one row per person with any proof. */
    @Query("""
            select p.userId, count(p), sum(case when p.reviewStatus = 'VERIFIED' then 1 else 0 end)
            from ProofSubmission p
            where p.removed = false
            group by p.userId
            """)
    List<Object[]> countByUser();

    /** Work to show on Explore: verified first, then most reviewed, then newest. Suspected copies stay out. */
    @Query("""
            select p from ProofSubmission p
            where p.duplicateOfProofId is null and p.removed = false
            order by case when p.reviewStatus = 'VERIFIED' then 0 else 1 end, p.reviewCount desc, p.createdAt desc
            """)
    List<ProofSubmission> findForExplore(Pageable pageable);

    /** Other people's unverified proofs this user hasn't reviewed yet, least-reviewed first. */
    @Query("""
            select p from ProofSubmission p
            where p.userId <> :userId
              and p.removed = false
              and coalesce(p.reviewStatus, 'PENDING_REVIEW') <> 'VERIFIED'
              and not exists (
                  select r.id from ProofReview r
                  where r.proofId = p.id and r.reviewerId = :userId
              )
            order by p.reviewCount asc, p.createdAt desc
            """)
    List<ProofSubmission> findReviewQueue(@Param("userId") UUID userId, Pageable pageable);

    @Modifying
    @Query("update ProofSubmission p set p.ownerName = :name where p.userId = :userId")
    void refreshOwnerName(@Param("userId") UUID userId, @Param("name") String name);

    @Query("select p.createdAt from ProofSubmission p where p.createdAt >= :since and p.removed = false")
    List<java.time.Instant> sharedSince(@Param("since") java.time.Instant since);

    @Query("select p.reviewedAt from ProofSubmission p where p.reviewStatus = 'VERIFIED' and p.reviewedAt >= :since and p.removed = false")
    List<java.time.Instant> verifiedSince(@Param("since") java.time.Instant since);

}

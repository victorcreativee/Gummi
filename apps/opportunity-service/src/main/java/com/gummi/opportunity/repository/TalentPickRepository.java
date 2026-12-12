package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.TalentPick;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TalentPickRepository extends JpaRepository<TalentPick, UUID> {

    List<TalentPick> findByListIdInOrderByAddedAtDesc(Collection<UUID> listIds);

    Optional<TalentPick> findByListIdAndUserId(UUID listId, UUID userId);

    long countByListId(UUID listId);

    void deleteByListId(UUID listId);

    /** How many different people have this person on a shortlist. Never who. */
    @Query("select count(distinct l.ownerId) from TalentPick p, TalentList l where p.listId = l.id and p.userId = :userId")
    long countShortlistersOf(@Param("userId") UUID userId);
}

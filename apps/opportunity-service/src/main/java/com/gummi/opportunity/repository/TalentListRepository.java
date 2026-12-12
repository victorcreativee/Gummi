package com.gummi.opportunity.repository;

import com.gummi.opportunity.model.TalentList;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TalentListRepository extends JpaRepository<TalentList, UUID> {

    List<TalentList> findByOwnerIdOrderByCreatedAtAsc(UUID ownerId);

    long countByOwnerId(UUID ownerId);

    boolean existsByOwnerIdAndNameIgnoreCase(UUID ownerId, String name);
}

package com.gummi.user.repository;

import com.gummi.user.model.SavedItem;
import com.gummi.user.model.SavedKind;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SavedItemRepository extends JpaRepository<SavedItem, UUID> {
    List<SavedItem> findByUserIdOrderBySavedAtDesc(UUID userId);
    Optional<SavedItem> findByUserIdAndKindAndTargetId(UUID userId, SavedKind kind, UUID targetId);
    long countByUserId(UUID userId);
    List<SavedItem> findByKindInAndRemindedAtIsNull(java.util.Collection<SavedKind> kinds);
}

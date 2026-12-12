package com.gummi.user.repository;

import com.gummi.user.model.ProfileView;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ProfileViewRepository extends JpaRepository<ProfileView, UUID> {

    boolean existsByOwnerIdAndViewerIdAndKindAndObjectIdAndDay(UUID ownerId, UUID viewerId, String kind, UUID objectId, LocalDate day);

    List<ProfileView> findByOwnerIdAndDayGreaterThanEqual(UUID ownerId, LocalDate since);
}

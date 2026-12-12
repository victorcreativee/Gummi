package com.gummi.user.repository;

import com.gummi.user.model.Community;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommunityRepository extends JpaRepository<Community, UUID> {

    List<Community> findByRemovedFalseOrderByCreatedAtDesc();

    List<Community> findByIdInAndRemovedFalse(List<UUID> ids);
}

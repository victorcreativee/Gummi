package com.gummi.auth.repository;

import com.gummi.auth.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);

    @org.springframework.data.jpa.repository.Query("select u.id from User u where u.suspended = true")
    java.util.List<UUID> findSuspendedIds();
}
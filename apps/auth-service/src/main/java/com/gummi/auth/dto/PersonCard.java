package com.gummi.auth.dto;

import com.gummi.auth.model.User;

import java.time.Instant;
import java.util.UUID;

/** The public face of an account: never the email or anything used to sign in. */
public record PersonCard(UUID id, String fullName, String role, Instant joinedAt) {

    public static PersonCard of(User user) {
        return new PersonCard(user.getId(), user.getFullName(), user.getRole().name(), user.getCreatedAt());
    }
}

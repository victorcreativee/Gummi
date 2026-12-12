package com.gummi.auth.dto;

import java.time.Instant;
import java.util.UUID;

/** An account as the admin dashboard sees it. */
public record AdminPerson(UUID id, String fullName, String role, Instant joinedAt, boolean suspended, boolean admin) {
}

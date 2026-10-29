package com.gummi.opportunity.dto;

import java.util.UUID;

/** Who is acting. The gateway fills these from the login token, never from the client. */
public record Actor(UUID id, String name, String role) {

    public String displayName() {
        return name == null || name.isBlank() ? "GUMMI member" : name.trim();
    }
}

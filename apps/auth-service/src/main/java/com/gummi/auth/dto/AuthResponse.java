package com.gummi.auth.dto;

import java.util.UUID;

public class AuthResponse {

    private UUID userId;
    private String fullName;
    private String email;
    private String role;
    private String token;
    /** Whether this person runs Gummi. Decided on the server from configuration, never chosen. */
    private boolean admin;

    public AuthResponse(UUID userId, String fullName, String email, String role, String token, boolean admin) {
        this(userId, fullName, email, role, token);
        this.admin = admin;
    }

    public AuthResponse(UUID userId, String fullName, String email, String role, String token) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.token = token;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public boolean isAdmin() {
        return admin;
    }

    public String getToken() {
        return token;
    }
}
package com.gummi.auth.controller;

import com.gummi.auth.dto.AuthResponse;
import com.gummi.auth.dto.ForgotPasswordRequest;
import com.gummi.auth.dto.LoginRequest;
import com.gummi.auth.dto.PersonCard;
import com.gummi.auth.dto.RegisterRequest;
import com.gummi.auth.dto.ResetPasswordRequest;
import com.gummi.auth.service.AuthService;
import com.gummi.auth.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @GetMapping("/api/auth/health")
    public Map<String, Object> health() {
        return Map.of(
                "success", true,
                "service", "auth-service",
                "status", "healthy",
                "timestamp", Instant.now().toString()
        );
    }

    @PostMapping("/api/auth/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/api/auth/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** The same answer whether or not the account exists. */
    @PostMapping("/api/auth/forgot-password")
    public Map<String, Object> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.email());
        return Map.of("success", true);
    }

    @PostMapping("/api/auth/reset-password")
    public Map<String, Object> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.token(), request.password());
        return Map.of("success", true);
    }

    /** Service to service: the gateway has no route here, so nobody can reach it from outside. */
    @PostMapping("/internal/experts/{userId}")
    public AuthResponse promoteToExpert(@PathVariable UUID userId) {
        return authService.promoteToExpert(userId);
    }

    /** Everyone on GUMMI, for Explore. Names and roles only. */
    @GetMapping("/api/auth/people")
    public List<PersonCard> getPeople() {
        return authService.getPeople();
    }

    @GetMapping("/api/auth/people/{userId}")
    public PersonCard getPerson(@PathVariable UUID userId) {
        return authService.getPerson(userId);
    }
}

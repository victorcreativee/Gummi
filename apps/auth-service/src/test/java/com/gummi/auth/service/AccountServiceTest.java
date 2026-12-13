package com.gummi.auth.service;

import com.gummi.auth.dto.AccountRequests;
import com.gummi.auth.dto.AuthResponse;
import com.gummi.auth.model.User;
import com.gummi.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccountServiceTest {

    private final UUID userId = UUID.randomUUID();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final Instant now = Instant.parse("2026-12-13T09:30:15.750Z");
    private UserRepository users;
    private AccountService accounts;
    private User user;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        JwtService jwt = new JwtService(new AdminList(""));
        ReflectionTestUtils.setField(jwt, "jwtSecret", "a-test-secret-that-is-long-enough-for-hs384-signing-0123456789");
        ReflectionTestUtils.setField(jwt, "expirationMs", 86_400_000L);
        accounts = new AccountService(users, encoder, jwt, new AdminList(""), Duration.ofDays(1),
                Clock.fixed(now, ZoneOffset.UTC), new SignInGuard());

        user = new User();
        ReflectionTestUtils.setField(user, "id", userId);
        user.setEmail("aline@example.test");
        user.setFullName("Aline");
        user.setPasswordHash(encoder.encode("old-password"));
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(users.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void changingThePasswordNeedsTheCurrentOne() {
        IllegalArgumentException wrong = assertThrows(IllegalArgumentException.class, () ->
                accounts.changePassword(new AccountRequests.ChangePassword(userId, "guess", "new-password-1")));
        assertEquals("Your current password isn't right.", wrong.getMessage());
        assertThrows(IllegalArgumentException.class, () ->
                accounts.changePassword(new AccountRequests.ChangePassword(userId, "old-password", "old-password")));
        verify(users, never()).save(any());
    }

    @Test
    void aNewPasswordEndsOtherSessionsAndKeepsThisOne() {
        AuthResponse fresh = accounts.changePassword(
                new AccountRequests.ChangePassword(userId, "old-password", "new-password-1"));

        assertTrue(encoder.matches("new-password-1", user.getPasswordHash()));
        assertEquals(now, user.getPasswordChangedAt());
        assertEquals(Instant.parse("2026-12-13T09:30:15Z"), user.getSessionsValidAfter());
        assertNotNull(fresh.getToken());
    }

    @Test
    void signingOutEverywhereSetsTheCutOffInWholeSeconds() {
        accounts.signOutEverywhere(userId);
        assertEquals(Instant.parse("2026-12-13T09:30:15Z"), user.getSessionsValidAfter());
        assertNull(user.getPasswordChangedAt());
    }

    @Test
    void suspendedAccountsCannotUseIt() {
        ReflectionTestUtils.setField(user, "suspended", true);
        assertThrows(IllegalArgumentException.class, () -> accounts.signOutEverywhere(userId));
    }

    @Test
    void theGatewayGetsRecentCutOffsAsEpochSeconds() {
        user.endSessions(now);
        when(users.findBySessionsValidAfterAfter(now.minus(Duration.ofDays(1)))).thenReturn(List.of(user));
        assertEquals(Map.of(userId.toString(), now.getEpochSecond()), accounts.endedSessions());
    }
}

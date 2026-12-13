package com.gummi.auth.service;

import com.gummi.auth.dto.LoginRequest;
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
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SignInGuardTest {

    /** A clock the test can move forward. */
    static final class MovingClock extends Clock {
        Instant now = Instant.parse("2026-12-13T09:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
        void move(Duration d) { now = now.plus(d); }
    }

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final UUID userId = UUID.randomUUID();
    private MovingClock clock;
    private SignInGuard guard;
    private SafetyNotice notice;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        clock = new MovingClock();
        guard = new SignInGuard(clock);
        notice = mock(SafetyNotice.class);
        UserRepository users = mock(UserRepository.class);
        JwtService jwt = new JwtService(new AdminList(""));
        ReflectionTestUtils.setField(jwt, "jwtSecret", "a-test-secret-that-is-long-enough-for-hs384-signing-0123456789");
        ReflectionTestUtils.setField(jwt, "expirationMs", 86_400_000L);
        auth = new AuthService(users, encoder, jwt, new AdminList(""), guard, notice);

        User user = new User();
        ReflectionTestUtils.setField(user, "id", userId);
        user.setEmail("aline@example.test");
        user.setFullName("Aline");
        user.setPasswordHash(encoder.encode("right-password"));
        when(users.findByEmail("aline@example.test")).thenReturn(Optional.of(user));
        when(users.findByEmail("nobody@example.test")).thenReturn(Optional.empty());
    }

    private LoginRequest login(String email, String password) {
        LoginRequest request = new LoginRequest();
        ReflectionTestUtils.setField(request, "email", email);
        ReflectionTestUtils.setField(request, "password", password);
        return request;
    }

    @Test
    void fiveWrongPasswordsPauseTheAccountEvenForTheRightOne() {
        for (int i = 0; i < 4; i++) {
            assertThrows(IllegalArgumentException.class, () -> auth.login(login("aline@example.test", "guess")));
        }
        verifyNoInteractions(notice);
        assertThrows(IllegalArgumentException.class, () -> auth.login(login("Aline@Example.test ", "guess")));
        verify(notice).send(eq(userId), contains("paused for 15 minutes"), eq("/settings/account"));

        TooManyAttemptsException paused = assertThrows(TooManyAttemptsException.class,
                () -> auth.login(login("aline@example.test", "right-password")));
        assertTrue(paused.getMessage().contains("15 minutes"));

        clock.move(Duration.ofMinutes(15).plusSeconds(1));
        assertNotNull(auth.login(login("aline@example.test", "right-password")).getToken());
    }

    @Test
    void failuresOlderThanFifteenMinutesDoNotCount() {
        for (int i = 0; i < 4; i++) guard.failed("email:a");
        clock.move(Duration.ofMinutes(16));
        assertFalse(guard.failed("email:a"));
        assertDoesNotThrow(() -> guard.check("email:a"));
    }

    @Test
    void aRightPasswordClearsTheCount() {
        for (int i = 0; i < 4; i++) {
            assertThrows(IllegalArgumentException.class, () -> auth.login(login("aline@example.test", "guess")));
        }
        auth.login(login("aline@example.test", "right-password"));
        assertThrows(IllegalArgumentException.class, () -> auth.login(login("aline@example.test", "guess")));
        assertDoesNotThrow(() -> guard.check(SignInGuard.emailKey("aline@example.test")));
    }

    @Test
    void unknownEmailsAnswerTheSameWayAndPauseTheSameWay() {
        IllegalArgumentException unknown = assertThrows(IllegalArgumentException.class,
                () -> auth.login(login("nobody@example.test", "guess")));
        assertEquals("Invalid email or password", unknown.getMessage());
        for (int i = 0; i < 4; i++) {
            assertThrows(IllegalArgumentException.class, () -> auth.login(login("nobody@example.test", "guess")));
        }
        assertThrows(TooManyAttemptsException.class, () -> auth.login(login("nobody@example.test", "guess")));
        verifyNoInteractions(notice);
    }

    @Test
    void theWaitIsRoundedUpToWholeMinutes() {
        for (int i = 0; i < 5; i++) guard.failed("k");
        clock.move(Duration.ofMinutes(14).plusSeconds(30));
        TooManyAttemptsException e = assertThrows(TooManyAttemptsException.class, () -> guard.check("k"));
        assertTrue(e.getMessage().contains("1 minute,"), e.getMessage());
    }
}

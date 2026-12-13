package com.gummi.auth.service;

import com.gummi.auth.dto.AccountRequests;
import com.gummi.auth.dto.AuthResponse;
import com.gummi.auth.model.User;
import com.gummi.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeping your own account safe: change the password while signed in, and end every other session.
 * Both hand back a fresh token, so the device that asked stays signed in and every other one doesn't.
 */
@Service
public class AccountService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final AdminList admins;
    private final Duration tokenLifetime;
    private final Clock clock;
    private final SignInGuard guard;

    @Autowired
    public AccountService(UserRepository users, PasswordEncoder encoder, JwtService jwt, AdminList admins,
                          @Value("${gummi.jwt.expiration-ms}") long expirationMs, SignInGuard guard) {
        this(users, encoder, jwt, admins, Duration.ofMillis(expirationMs), Clock.systemUTC(), guard);
    }

    AccountService(UserRepository users, PasswordEncoder encoder, JwtService jwt, AdminList admins,
                   Duration tokenLifetime, Clock clock, SignInGuard guard) {
        this.guard = guard;
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.admins = admins;
        this.tokenLifetime = tokenLifetime;
        this.clock = clock;
    }

    public AccountRequests.View me(UUID userId) {
        User user = find(userId);
        return new AccountRequests.View(user.getFullName(), user.getEmail(), user.getRole().name(),
                user.getCreatedAt(), user.getPasswordChangedAt(), user.getSessionsValidAfter());
    }

    @Transactional
    public AuthResponse changePassword(AccountRequests.ChangePassword request) {
        User user = find(request.userId());
        // A stolen session shouldn't become a way to guess the password.
        String key = SignInGuard.accountKey(user.getId());
        guard.check(key);
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            guard.failed(key);
            throw new IllegalArgumentException("Your current password isn't right.");
        }
        guard.cleared(key);
        if (request.currentPassword().equals(request.newPassword())) {
            throw new IllegalArgumentException("Choose a password you aren't using now.");
        }
        admins.requireStrongPassword(user.getEmail(), request.newPassword());
        user.passwordChanged(encoder.encode(request.newPassword()), clock.instant());
        return fresh(users.save(user));
    }

    @Transactional
    public AuthResponse signOutEverywhere(UUID userId) {
        User user = find(userId);
        user.endSessions(clock.instant());
        return fresh(users.save(user));
    }

    /**
     * Who has ended sessions recently, and from when, in epoch seconds. Older cut-offs are left out:
     * every token from before them has expired anyway.
     */
    public Map<String, Long> endedSessions() {
        Map<String, Long> ended = new LinkedHashMap<>();
        for (User user : users.findBySessionsValidAfterAfter(clock.instant().minus(tokenLifetime))) {
            ended.put(user.getId().toString(), user.getSessionsValidAfter().getEpochSecond());
        }
        return ended;
    }

    private AuthResponse fresh(User user) {
        return new AuthResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole().name(),
                jwt.generateToken(user), jwt.isAdmin(user));
    }

    private User find(UUID userId) {
        User user = users.findById(userId).orElseThrow(() -> new IllegalArgumentException("We couldn't find your account."));
        if (user.isSuspended()) {
            throw new IllegalArgumentException("This account is suspended.");
        }
        return user;
    }
}

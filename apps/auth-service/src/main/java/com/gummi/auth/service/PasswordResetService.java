package com.gummi.auth.service;

import com.gummi.auth.model.PasswordResetToken;
import com.gummi.auth.model.User;
import com.gummi.auth.repository.PasswordResetTokenRepository;
import com.gummi.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class PasswordResetService {

    private static final Duration LINK_LIFETIME = Duration.ofMinutes(30);
    /** One email a minute per account, so this can't be used to flood someone's inbox. */
    private static final Duration COOLDOWN = Duration.ofMinutes(1);
    private static final String INVALID_LINK = "This reset link has expired or was already used. Please ask for a new one.";

    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final ResetMailer mailer;
    private final String webUrl;
    private final AdminList admins;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(
            UserRepository users,
            PasswordResetTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            ResetMailer mailer,
            @Value("${gummi.web-url}") String webUrl,
            AdminList admins
    ) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailer = mailer;
        this.webUrl = webUrl;
        this.admins = admins;
    }

    /** Says nothing about whether the account exists: callers always get the same answer. */
    @Transactional
    public void requestReset(String email) {
        users.findByEmail(email.toLowerCase().trim()).ifPresent(user -> {
            boolean tooSoon = tokens.findFirstByUserIdOrderByCreatedAtDesc(user.getId())
                    .filter(last -> last.getCreatedAt().isAfter(Instant.now().minus(COOLDOWN)))
                    .isPresent();
            if (!tooSoon) {
                issueLink(user);
            }
        });
    }

    private void issueLink(User user) {
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);

        // Only the newest link works.
        tokens.deleteByUserId(user.getId());
        tokens.flush();
        tokens.save(new PasswordResetToken(user.getId(), hash(token), Instant.now().plus(LINK_LIFETIME)));

        mailer.send(user.getEmail(), user.getFullName(), webUrl + "/reset-password?token=" + token);
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken reset = tokens.findByTokenHash(hash(token))
                .filter(found -> !found.isExpired())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_LINK));
        User user = users.findById(reset.getUserId())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_LINK));

        admins.requireStrongPassword(user.getEmail(), newPassword);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        tokens.deleteByUserId(user.getId());
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

package com.gummi.auth.service;

import com.gummi.auth.model.PasswordResetToken;
import com.gummi.auth.model.User;
import com.gummi.auth.repository.PasswordResetTokenRepository;
import com.gummi.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PasswordResetServiceTest {

    private final UUID userId = UUID.randomUUID();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private UserRepository users;
    private PasswordResetTokenRepository tokens;
    private ResetMailer mailer;
    private PasswordResetService service;
    private User user;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        tokens = mock(PasswordResetTokenRepository.class);
        mailer = mock(ResetMailer.class);
        service = new PasswordResetService(users, tokens, encoder, mailer, "http://localhost:6030", new AdminList(""));

        user = new User();
        ReflectionTestUtils.setField(user, "id", userId);
        user.setEmail("aline@example.test");
        user.setFullName("Aline");
        user.setPasswordHash(encoder.encode("old-password"));
        when(users.findByEmail("aline@example.test")).thenReturn(Optional.of(user));
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(tokens.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.empty());
    }

    /** Requests a reset and returns the token from the emailed link, plus what was stored. */
    private String requestLink() {
        service.requestReset("  Aline@Example.test ");
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(eq("aline@example.test"), eq("Aline"), link.capture());
        return link.getValue().substring(link.getValue().indexOf("token=") + 6);
    }

    private PasswordResetToken stored() {
        ArgumentCaptor<PasswordResetToken> saved = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(saved.capture());
        return saved.getValue();
    }

    private String hashOf(PasswordResetToken token) {
        return (String) ReflectionTestUtils.getField(token, "tokenHash");
    }

    @Test
    void unknownEmailsSendNothingAndRaiseNothing() {
        service.requestReset("nobody@example.test");
        verify(mailer, never()).send(any(), any(), any());
        verify(tokens, never()).save(any());
    }

    @Test
    void onlyAHashOfTheTokenIsStored() {
        String token = requestLink();
        assertNotEquals(token, hashOf(stored()));
        assertEquals(64, hashOf(stored()).length());
    }

    @Test
    void aValidLinkChangesThePasswordAndIsUsedUp() {
        String token = requestLink();
        PasswordResetToken stored = stored();
        when(tokens.findByTokenHash(hashOf(stored))).thenReturn(Optional.of(stored));

        service.resetPassword(token, "new-password");

        assertTrue(encoder.matches("new-password", user.getPasswordHash()));
        verify(tokens, atLeast(2)).deleteByUserId(userId);
    }

    @Test
    void wrongAndExpiredLinksAreRefused() {
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.resetPassword("made-up", "new-password"));

        PasswordResetToken expired = new PasswordResetToken(userId, "hash", Instant.now().minusSeconds(1));
        when(tokens.findByTokenHash(anyString())).thenReturn(Optional.of(expired));
        assertThrows(IllegalArgumentException.class, () -> service.resetPassword("old", "new-password"));

        assertTrue(encoder.matches("old-password", user.getPasswordHash()));
    }

    @Test
    void repeatRequestsWithinAMinuteSendNoSecondEmail() {
        PasswordResetToken recent = new PasswordResetToken(userId, "hash", Instant.now().plusSeconds(1800));
        when(tokens.findFirstByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Optional.of(recent));

        service.requestReset("aline@example.test");

        verify(mailer, never()).send(any(), any(), any());
    }
}

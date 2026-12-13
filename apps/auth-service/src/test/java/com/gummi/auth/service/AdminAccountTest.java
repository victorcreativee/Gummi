package com.gummi.auth.service;

import com.gummi.auth.dto.RegisterRequest;
import com.gummi.auth.model.User;
import com.gummi.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminAccountTest {

    private static final String ADMIN = "owner@example.test";

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserRepository users;
    private AuthService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        AdminList admins = new AdminList(ADMIN);
        JwtService jwt = new JwtService(admins);
        ReflectionTestUtils.setField(jwt, "jwtSecret", "a-test-secret-that-is-long-enough-for-hmac-sha-256");
        ReflectionTestUtils.setField(jwt, "expirationMs", 60000L);
        service = new AuthService(users, encoder, jwt, admins, new SignInGuard(), mock(SafetyNotice.class));
        when(users.findByEmail(any())).thenReturn(Optional.empty());
        when(users.save(any())).thenAnswer(call -> {
            User user = call.getArgument(0);
            if (user.getId() == null) ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
            return user;
        });
    }

    private RegisterRequest signUp(String email) {
        RegisterRequest request = new RegisterRequest();
        ReflectionTestUtils.setField(request, "fullName", "Someone");
        ReflectionTestUtils.setField(request, "email", email);
        ReflectionTestUtils.setField(request, "password", "long-enough-password");
        return request;
    }

    @Test
    void nobodyCanSignUpWithAnAdminsEmail() {
        assertThrows(IllegalArgumentException.class, () -> service.register(signUp("Owner@Example.test")));
        verify(users, never()).save(any());
    }

    @Test
    void everyoneElseSignsUpAsUsual() {
        assertFalse(service.register(signUp("aline@example.test")).isAdmin());
    }

    @Test
    void theServerCreatesTheAdminAccount() {
        var admin = service.setUpAdmin(ADMIN, "Victor", "a-strong-passphrase");
        assertTrue(admin.admin());
    }

    @Test
    void anAdminPasswordNeedsTwelveCharacters() {
        assertThrows(IllegalArgumentException.class, () -> service.setUpAdmin(ADMIN, "Victor", "short-pass"));
    }

    @Test
    void onlyListedEmailsCanBeSetUp() {
        assertThrows(IllegalArgumentException.class, () -> service.setUpAdmin("intruder@example.test", "X", "a-strong-passphrase"));
    }

    @Test
    void settingUpTakesBackAnAccountSomeoneElseCreated() {
        User squatter = new User();
        ReflectionTestUtils.setField(squatter, "id", UUID.randomUUID());
        squatter.setEmail(ADMIN);
        squatter.setFullName("Not the owner");
        squatter.setPasswordHash(encoder.encode("their-password"));
        when(users.findByEmail(ADMIN)).thenReturn(Optional.of(squatter));

        service.setUpAdmin(ADMIN, "Victor", "a-strong-passphrase");

        assertTrue(encoder.matches("a-strong-passphrase", squatter.getPasswordHash()));
        assertFalse(encoder.matches("their-password", squatter.getPasswordHash()));
    }
}

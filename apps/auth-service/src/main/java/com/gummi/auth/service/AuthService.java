package com.gummi.auth.service;

import com.gummi.auth.dto.AdminPerson;
import com.gummi.auth.dto.AuthResponse;
import com.gummi.auth.dto.LoginRequest;
import com.gummi.auth.dto.PersonCard;
import com.gummi.auth.dto.RegisterRequest;
import com.gummi.auth.model.Role;
import com.gummi.auth.model.User;
import com.gummi.auth.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AdminList admins;
    private final SignInGuard guard;
    private final SafetyNotice notice;
    /** Checked against when the email is unknown, so both answers take as long as each other. */
    private final String decoyHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AdminList admins,
            SignInGuard guard,
            SafetyNotice notice
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.admins = admins;
        this.guard = guard;
        this.notice = notice;
        this.decoyHash = passwordEncoder.encode("decoy-" + java.util.UUID.randomUUID());
    }

    /**
     * Run from the server's own command line, never from the website. Creates the account for an
     * email on the admin list, or sets a new password on it if someone else got there first.
     */
    public AdminPerson setUpAdmin(String email, String fullName, String password) {
        String cleanEmail = email == null ? "" : email.toLowerCase().trim();
        if (!admins.isAdmin(cleanEmail)) {
            throw new IllegalArgumentException("Add this email to GUMMI_ADMIN_EMAILS first, then restart the auth service.");
        }
        admins.requireStrongPassword(cleanEmail, password);
        User user = userRepository.findByEmail(cleanEmail).orElseGet(User::new);
        if (user.getId() == null) {
            user.setEmail(cleanEmail);
            user.setRole(Role.MEMBER);
        }
        if (fullName != null && !fullName.isBlank()) user.setFullName(fullName.trim());
        if (user.getFullName() == null) user.setFullName("Gummi admin");
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setSuspended(false);
        User saved = userRepository.save(user);
        return new AdminPerson(saved.getId(), saved.getFullName(), saved.getRole().name(), saved.getCreatedAt(),
                saved.isSuspended(), true);
    }

    public List<PersonCard> getPeople() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(PersonCard::of)
                .toList();
    }

    public PersonCard getPerson(UUID userId) {
        return userRepository.findById(userId)
                .map(PersonCard::of)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "We couldn't find that person."));
    }

    public AuthResponse register(RegisterRequest request) {
        String cleanEmail = request.getEmail().toLowerCase().trim();

        if (userRepository.existsByEmail(cleanEmail)) {
            throw new IllegalArgumentException("An account with this email already exists");
        }
        // Admin accounts are made on the server, so nobody can claim an admin's address by signing up first.
        if (admins.isAdmin(cleanEmail)) {
            throw new IllegalArgumentException("This email can't be used to sign up here.");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(resolveSignupRole(request.getRole()));

        User savedUser = userRepository.save(user);
        String token = jwtService.generateToken(savedUser);

        return new AuthResponse(savedUser.getId(), savedUser.getFullName(), savedUser.getEmail(),
                savedUser.getRole().name(), token, jwtService.isAdmin(savedUser));
    }

    public AuthResponse login(LoginRequest request) {
        String cleanEmail = request.getEmail().toLowerCase().trim();
        String key = SignInGuard.emailKey(cleanEmail);
        guard.check(key);

        User user = userRepository.findByEmail(cleanEmail).orElse(null);
        boolean passwordMatches = passwordEncoder.matches(
                request.getPassword(),
                user == null ? decoyHash : user.getPasswordHash()
        );

        if (user == null || !passwordMatches) {
            if (guard.failed(key) && user != null) {
                notice.send(user.getId(), "Someone entered a wrong password for your account " + SignInGuard.MAX_FAILURES
                        + " times, so signing in is paused for 15 minutes. If it was you, reset your password to get in now. "
                        + "If not, your password is still safe; change it if you think someone knows it.",
                        "/settings/account");
            }
            throw new IllegalArgumentException("Invalid email or password");
        }
        if (user.isSuspended()) {
            throw new IllegalArgumentException("This account is suspended. Contact Gummi if you think this is a mistake.");
        }
        guard.cleared(key);

        String token = jwtService.generateToken(user);

        return new AuthResponse(user.getId(), user.getFullName(), user.getEmail(),
                user.getRole().name(), token, jwtService.isAdmin(user));
    }

    /** Only the evaluator's rule leads here. A fresh token carries the new role straight away. */
    public AuthResponse promoteToExpert(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "We couldn't find that person."));
        if (user.getRole() != Role.MEMBER) {
            throw new IllegalArgumentException("Only Members can become Experts.");
        }
        user.setRole(Role.EXPERT);
        User saved = userRepository.save(user);
        return new AuthResponse(saved.getId(), saved.getFullName(), saved.getEmail(), saved.getRole().name(),
                jwtService.generateToken(saved));
    }

    /** Everyone, newest first, for the admin dashboard. Emails stay out of it. */
    public List<AdminPerson> adminPeople() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(user -> new AdminPerson(user.getId(), user.getFullName(), user.getRole().name(), user.getCreatedAt(),
                        user.isSuspended(), jwtService.isAdmin(user)))
                .toList();
    }

    public AdminPerson suspend(UUID userId, boolean suspended) {
        User user = found(userId);
        if (suspended && jwtService.isAdmin(user)) {
            throw new IllegalArgumentException("Admins can't be suspended from the dashboard.");
        }
        user.setSuspended(suspended);
        User saved = userRepository.save(user);
        return new AdminPerson(saved.getId(), saved.getFullName(), saved.getRole().name(), saved.getCreatedAt(),
                saved.isSuspended(), jwtService.isAdmin(saved));
    }

    /** Expert status can be taken back, never given: that only happens by rule. */
    public AdminPerson removeExpert(UUID userId) {
        User user = found(userId);
        if (user.getRole() != Role.EXPERT) {
            throw new IllegalArgumentException("This person isn't an Expert.");
        }
        user.setRole(Role.MEMBER);
        User saved = userRepository.save(user);
        return new AdminPerson(saved.getId(), saved.getFullName(), saved.getRole().name(), saved.getCreatedAt(),
                saved.isSuspended(), jwtService.isAdmin(saved));
    }

    public List<UUID> suspendedIds() {
        return userRepository.findSuspendedIds();
    }

    private User found(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "We couldn't find that person."));
    }

    private Role resolveSignupRole(String requested) {
        if (requested == null || requested.isBlank()) {
            return Role.MEMBER;
        }

        Role role;
        try {
            role = Role.valueOf(requested.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Choose Member, Organization or Partner");
        }

        if (!role.isSelfAssignable()) {
            throw new IllegalArgumentException("Expert status is earned through verified work. Join as a Member first.");
        }

        return role;
    }
}

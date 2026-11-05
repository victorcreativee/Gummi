package com.gummi.auth.service;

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

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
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

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(resolveSignupRole(request.getRole()));

        User savedUser = userRepository.save(user);
        String token = jwtService.generateToken(savedUser);

        return new AuthResponse(
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getRole().name(),
                token
        );
    }

    public AuthResponse login(LoginRequest request) {
        String cleanEmail = request.getEmail().toLowerCase().trim();

        User user = userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        boolean passwordMatches = passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash()
        );

        if (!passwordMatches) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                token
        );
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

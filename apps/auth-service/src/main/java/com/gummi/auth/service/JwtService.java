package com.gummi.auth.service;

import com.gummi.auth.model.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    @Value("${gummi.jwt.secret}")
    private String jwtSecret;

    @Value("${gummi.jwt.expiration-ms}")
    private long expirationMs;

    private final AdminList admins;

    public JwtService(AdminList admins) {
        this.admins = admins;
    }

    public boolean isAdmin(User user) {
        return admins.isAdmin(user.getEmail());
    }

    public String generateToken(User user) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));

        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("name", user.getFullName())
                .claim("role", user.getRole().name())
                .claim("admin", admins.isAdmin(user.getEmail()))
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
    }
}
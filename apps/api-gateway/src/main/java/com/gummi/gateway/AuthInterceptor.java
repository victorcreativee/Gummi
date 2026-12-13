package com.gummi.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Reads are public (profiles and proofs are meant to be seen). Every write must
 * carry a valid token, and the gateway — not the browser — decides who the caller is.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    static final String WEBHOOK = "/api/payments/webhook/flutterwave";

    private final SecretKey key;
    private final SuspendedAccounts suspended;
    private final EndedSessions ended;

    public AuthInterceptor(@Value("${gummi.jwt.secret}") String jwtSecret, SuspendedAccounts suspended,
                           EndedSessions ended) {
        this.key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.suspended = suspended;
        this.ended = ended;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String method = request.getMethod();
        if (HttpMethod.GET.matches(method) || HttpMethod.OPTIONS.matches(method)) {
            return true;
        }

        // Flutterwave has no Gummi login: the payment service checks its shared secret instead.
        if (WEBHOOK.equals(request.getRequestURI())) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(response, "Please log in to continue.");
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(header.substring(7))
                    .getPayload();
            if (suspended.isSuspended(claims.getSubject())) {
                return reject(response, "This account is suspended. Contact Gummi if you think this is a mistake.");
            }
            if (ended.isEnded(claims.getSubject(), claims.getIssuedAt())) {
                return reject(response, "You were signed out. Please log in again.");
            }
            request.setAttribute(
                    AuthenticatedUser.ATTRIBUTE,
                    new AuthenticatedUser(
                            claims.getSubject(),
                            claims.get("role", String.class),
                            claims.get("name", String.class),
                            Boolean.TRUE.equals(claims.get("admin", Boolean.class)),
                            claims.get("email", String.class)
                    )
            );
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return reject(response, "Your session has expired. Please log in again.");
        }
    }

    private boolean reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
        return false;
    }
}

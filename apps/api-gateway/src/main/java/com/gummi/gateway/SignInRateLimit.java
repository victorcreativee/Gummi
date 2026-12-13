package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A ceiling on sign-in, sign-up and reset requests from one network address, against one machine
 * trying many accounts. Generous on purpose: a school or cybercafé shares one address between many
 * people. The per-account pause lives in auth-service.
 */
@Component
public class SignInRateLimit implements HandlerInterceptor {

    static final int MAX_REQUESTS = 60;
    static final Duration WINDOW = Duration.ofMinutes(10);
    private static final int MAX_TRACKED = 50_000;

    private final Map<String, Deque<Instant>> seen = new ConcurrentHashMap<>();
    private final Clock clock;

    public SignInRateLimit() {
        this(Clock.systemUTC());
    }

    SignInRateLimit(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if (!HttpMethod.POST.matches(request.getMethod())) return true;
        if (allow(request.getRemoteAddr())) return true;
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(WINDOW.toSeconds()));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"success\":false,\"message\":\"Too many attempts from this network. Please wait a few minutes and try again.\"}");
        return false;
    }

    boolean allow(String address) {
        Instant now = clock.instant();
        if (seen.size() > MAX_TRACKED) {
            seen.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || e.getValue().peekLast().isBefore(now.minus(WINDOW));
                }
            });
        }
        Deque<Instant> times = seen.computeIfAbsent(address == null ? "?" : address, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && times.peekFirst().isBefore(now.minus(WINDOW))) times.removeFirst();
            if (times.size() >= MAX_REQUESTS) return false;
            times.addLast(now);
            return true;
        }
    }
}

package com.gummi.auth.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stops password guessing. After {@value #MAX_FAILURES} wrong passwords for one account within 15
 * minutes, that account's sign-in pauses for 15 minutes, whoever is trying. Unknown emails are counted
 * the same way, so the answers never reveal which emails have accounts. Kept in memory: a restart
 * forgets it, which only ever errs towards letting someone try again.
 */
@Component
public class SignInGuard {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);
    static final Duration PAUSE = Duration.ofMinutes(15);
    private static final int MAX_TRACKED = 20_000;

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    @Autowired
    public SignInGuard() {
        this(Clock.systemUTC());
    }

    SignInGuard(Clock clock) {
        this.clock = clock;
    }

    private static final class Attempts {
        final Deque<Instant> failures = new ArrayDeque<>();
        Instant pausedUntil;
    }

    /** Throws while this key is paused. */
    public void check(String key) {
        Attempts found = attempts.get(key);
        if (found == null) return;
        synchronized (found) {
            Instant now = clock.instant();
            if (found.pausedUntil != null && now.isBefore(found.pausedUntil)) {
                long minutes = Math.max(1, (Duration.between(now, found.pausedUntil).toSeconds() + 59) / 60);
                throw new TooManyAttemptsException(minutes);
            }
        }
    }

    /** Records a wrong password. True when this one started a pause. */
    public boolean failed(String key) {
        if (attempts.size() > MAX_TRACKED) forgetStale();
        Attempts found = attempts.computeIfAbsent(key, k -> new Attempts());
        synchronized (found) {
            Instant now = clock.instant();
            found.failures.addLast(now);
            while (!found.failures.isEmpty() && found.failures.peekFirst().isBefore(now.minus(WINDOW))) {
                found.failures.removeFirst();
            }
            if (found.failures.size() >= MAX_FAILURES) {
                found.failures.clear();
                found.pausedUntil = now.plus(PAUSE);
                return true;
            }
            return false;
        }
    }

    /** A right password, or a reset through the emailed link, clears the count and any pause. */
    public void cleared(String key) {
        attempts.remove(key);
    }

    private void forgetStale() {
        Instant cutOff = clock.instant().minus(WINDOW.plus(PAUSE));
        attempts.entrySet().removeIf(e -> {
            Attempts a = e.getValue();
            synchronized (a) {
                boolean paused = a.pausedUntil != null && a.pausedUntil.isAfter(clock.instant());
                return !paused && (a.failures.isEmpty() || a.failures.peekLast().isBefore(cutOff));
            }
        });
    }

    public static String emailKey(String email) {
        return "email:" + email.toLowerCase().trim();
    }

    public static String accountKey(java.util.UUID userId) {
        return "account:" + userId;
    }
}

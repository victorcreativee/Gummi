package com.gummi.gateway;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class SignInRateLimitTest {

    static final class MovingClock extends Clock {
        Instant now = Instant.parse("2026-12-13T09:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void oneAddressGetsSixtyTriesInTenMinutesThenWaits() {
        MovingClock clock = new MovingClock();
        SignInRateLimit limit = new SignInRateLimit(clock);
        for (int i = 0; i < SignInRateLimit.MAX_REQUESTS; i++) assertTrue(limit.allow("10.0.0.1"));
        assertFalse(limit.allow("10.0.0.1"));
        assertTrue(limit.allow("10.0.0.2"), "other addresses are unaffected");

        clock.now = clock.now.plus(Duration.ofMinutes(10)).plusSeconds(1);
        assertTrue(limit.allow("10.0.0.1"));
    }
}

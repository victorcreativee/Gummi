package com.gummi.gateway;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PulseTest {

    /** Sunday 13 December 2026, 11:00 in Kigali. */
    private final Instant now = Instant.parse("2026-12-13T09:00:00Z");

    @Test
    void eightKigaliWeeksStartingMonday() {
        assertEquals("2026-10-19", Pulse.firstWeek(now).toString());
        assertEquals(Instant.parse("2026-10-18T22:00:00Z"), Pulse.since(now), "Monday 00:00 in Kigali is 22:00 UTC on Sunday");
    }

    @Test
    @SuppressWarnings("unchecked")
    void countsLandInTheirKigaliWeekAndChangeComparesTheLastTwoFullWeeks() {
        Map<String, Object> pulse = Pulse.build(now, Map.of(
                "joined", List.of(
                        Instant.parse("2026-12-06T21:30:00Z"),  // Sunday 23:30 UTC+2, the week of 30 Nov
                        Instant.parse("2026-12-06T22:30:00Z"),  // Monday 00:30 Kigali, the week of 7 Dec
                        Instant.parse("2026-12-08T10:00:00Z"),
                        Instant.parse("2026-12-12T10:00:00Z"),
                        Instant.parse("2026-12-13T08:00:00Z")), // today, Sunday: still the week of 7 Dec, in progress
                "hires", List.of()), List.of("projects"));

        List<String> weeks = (List<String>) pulse.get("weeks");
        assertEquals(8, weeks.size());
        assertEquals("2026-12-07", weeks.get(7));

        List<Map<String, Object>> metrics = (List<Map<String, Object>>) pulse.get("metrics");
        assertEquals(List.of("joined", "hires"), metrics.stream().map(m -> m.get("key")).toList(), "kept in loop order");
        Map<String, Object> joined = metrics.get(0);
        assertEquals(List.of(0, 0, 0, 0, 0, 0, 1, 4), joined.get("counts"));
        assertEquals(5, joined.get("total"));
        assertEquals(1, joined.get("lastFullWeek"));
        assertEquals(1, joined.get("change"));
        assertEquals(List.of("projects"), pulse.get("unavailable"));
    }
}

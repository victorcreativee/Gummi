package com.gummi.gateway;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/**
 * Weekly counts for the admin pulse, in Kigali weeks starting Monday. The latest week is the one
 * in progress, so it's compared with nothing; "change" compares the last two full weeks.
 */
final class Pulse {

    static final ZoneId KIGALI = ZoneId.of("Africa/Kigali");
    static final int WEEKS = 8;

    /** The steps of the loop, in order, with how the dashboard names them. */
    static final List<String[]> METRICS = List.of(
            new String[]{"joined", "Joined"},
            new String[]{"proofsShared", "Proofs shared"},
            new String[]{"reviewsGiven", "Reviews given"},
            new String[]{"proofsVerified", "Proofs verified"},
            new String[]{"professionals", "Became Professional"},
            new String[]{"opportunitiesPosted", "Opportunities posted"},
            new String[]{"applications", "Applications"},
            new String[]{"hires", "Offers accepted"},
            new String[]{"projectsStarted", "Projects started"},
            new String[]{"projectsFinished", "Projects finished"});

    private Pulse() {
    }

    static LocalDate firstWeek(Instant now) {
        LocalDate thisMonday = now.atZone(KIGALI).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return thisMonday.minusWeeks(WEEKS - 1);
    }

    static Instant since(Instant now) {
        return firstWeek(now).atStartOfDay(KIGALI).toInstant();
    }

    static Map<String, Object> build(Instant now, Map<String, List<Instant>> times, List<String> unavailable) {
        LocalDate first = firstWeek(now);
        List<String> weeks = new ArrayList<>();
        for (int i = 0; i < WEEKS; i++) weeks.add(first.plusWeeks(i).toString());

        List<Map<String, Object>> metrics = new ArrayList<>();
        for (String[] m : METRICS) {
            if (!times.containsKey(m[0])) continue;
            int[] counts = new int[WEEKS];
            for (Instant t : times.get(m[0])) {
                if (t == null) continue;
                long week = java.time.temporal.ChronoUnit.WEEKS.between(first, t.atZone(KIGALI).toLocalDate());
                if (week >= 0 && week < WEEKS) counts[(int) week]++;
            }
            int lastFull = counts[WEEKS - 2], before = counts[WEEKS - 3];
            Map<String, Object> metric = new LinkedHashMap<>();
            metric.put("key", m[0]);
            metric.put("label", m[1]);
            metric.put("counts", Arrays.stream(counts).boxed().toList());
            metric.put("total", Arrays.stream(counts).sum());
            metric.put("lastFullWeek", lastFull);
            metric.put("change", lastFull - before);
            metrics.add(metric);
        }

        Map<String, Object> pulse = new LinkedHashMap<>();
        pulse.put("weeks", weeks);
        pulse.put("metrics", metrics);
        pulse.put("unavailable", unavailable);
        pulse.put("generatedAt", now.toString());
        return pulse;
    }
}

package com.gummi.user.service;

import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.SavedItem;
import com.gummi.user.model.SavedKind;
import com.gummi.user.repository.SavedItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A saved opportunity or challenge closing within two days gets one reminder, unless the person
 * already applied or submitted. Days are Kigali days; a deadline is the last day it's open.
 */
@Component
@EnableScheduling
public class DeadlineReminders {

    private static final Logger log = LoggerFactory.getLogger(DeadlineReminders.class);
    static final int DAYS_AHEAD = 2;
    private static final ZoneId KIGALI = ZoneId.of("Africa/Kigali");

    private final SavedItemRepository saved;
    private final DeadlineClient deadlines;
    private final NotificationService notifications;
    private final Clock clock;

    @Autowired
    public DeadlineReminders(SavedItemRepository saved, DeadlineClient deadlines, NotificationService notifications) {
        this(saved, deadlines, notifications, Clock.system(KIGALI));
    }

    DeadlineReminders(SavedItemRepository saved, DeadlineClient deadlines, NotificationService notifications, Clock clock) {
        this.saved = saved;
        this.deadlines = deadlines;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 3_600_000, initialDelay = 120_000)
    public void run() {
        try {
            int sent = remind();
            if (sent > 0) log.info("Sent {} deadline reminders", sent);
        } catch (RuntimeException e) {
            // Try again next hour; nothing is marked reminded unless it was sent.
            log.warn("Deadline reminders skipped: {}", e.getMessage());
        }
    }

    /** Returns how many reminders went out. */
    public int remind() {
        List<SavedItem> waiting = saved.findByKindInAndRemindedAtIsNull(List.of(SavedKind.OPPORTUNITY, SavedKind.CHALLENGE));
        if (waiting.isEmpty()) return 0;
        Map<SavedKind, List<SavedItem>> byKind = waiting.stream().collect(Collectors.groupingBy(SavedItem::getKind));
        int sent = 0;
        sent += remind(byKind.getOrDefault(SavedKind.OPPORTUNITY, List.of()), deadlines::opportunities, "apply");
        sent += remind(byKind.getOrDefault(SavedKind.CHALLENGE, List.of()), deadlines::challenges, "submit your proof");
        return sent;
    }

    private int remind(List<SavedItem> items, Function<Collection<UUID>, List<DeadlineClient.Deadline>> lookup, String action) {
        if (items.isEmpty()) return 0;
        Set<UUID> ids = items.stream().map(SavedItem::getTargetId).collect(Collectors.toSet());
        Map<UUID, DeadlineClient.Deadline> found = lookup.apply(ids).stream()
                .collect(Collectors.toMap(DeadlineClient.Deadline::id, d -> d, (a, b) -> a));
        LocalDate today = LocalDate.now(clock);
        int sent = 0;
        for (SavedItem item : items) {
            DeadlineClient.Deadline d = found.get(item.getTargetId());
            if (d == null || !d.open() || d.closesOn() == null) continue;
            long days = ChronoUnit.DAYS.between(today, d.closesOn());
            if (days < 0 || days > DAYS_AHEAD) continue;
            if (d.actedIds() != null && d.actedIds().contains(item.getUserId())) {
                item.reminded(clock.instant()); // they've acted; never remind about this one
                saved.save(item);
                continue;
            }
            String when = days == 0 ? "closes today" : days == 1 ? "closes tomorrow" : "closes in " + days + " days";
            notifications.send(new SendNotificationRequest(item.getUserId(),
                    "“" + d.title() + "”, which you saved, " + when + ". If you mean to " + action + ", now's the time.",
                    item.getLink()));
            item.reminded(clock.instant());
            saved.save(item);
            sent++;
        }
        return sent;
    }
}

package com.gummi.user.service;

import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.SavedItem;
import com.gummi.user.model.SavedKind;
import com.gummi.user.repository.SavedItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DeadlineRemindersTest {

    private static final ZoneId KIGALI = ZoneId.of("Africa/Kigali");
    /** 23:30 on 13 December in Kigali, which is still the 13th there but 21:30 UTC. */
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-13T21:30:00Z"), KIGALI);
    private final LocalDate today = LocalDate.of(2026, 12, 13);

    private SavedItemRepository repo;
    private DeadlineClient client;
    private NotificationService notifications;
    private DeadlineReminders reminders;

    @BeforeEach
    void setUp() {
        repo = mock(SavedItemRepository.class);
        client = mock(DeadlineClient.class);
        notifications = mock(NotificationService.class);
        reminders = new DeadlineReminders(repo, client, notifications, clock);
    }

    private SavedItem item(SavedKind kind, UUID user, UUID target) {
        return new SavedItem(user, kind, target, "x");
    }

    @Test
    void remindsOnceForThingsClosingWithinTwoDays() {
        UUID aline = UUID.randomUUID(), soon = UUID.randomUUID(), later = UUID.randomUUID(), noDate = UUID.randomUUID();
        SavedItem a = item(SavedKind.OPPORTUNITY, aline, soon);
        SavedItem b = item(SavedKind.OPPORTUNITY, aline, later);
        SavedItem c = item(SavedKind.OPPORTUNITY, aline, noDate);
        when(repo.findByKindInAndRemindedAtIsNull(any())).thenReturn(List.of(a, b, c));
        when(client.opportunities(any())).thenReturn(List.of(
                new DeadlineClient.Deadline(soon, "Junior animator", true, today.plusDays(1), Set.of()),
                new DeadlineClient.Deadline(later, "Designer", true, today.plusDays(3), Set.of()),
                new DeadlineClient.Deadline(noDate, "Open call", true, null, Set.of())));

        assertEquals(1, reminders.remind());
        verify(notifications).send(argThat((SendNotificationRequest r) -> r.userId().equals(aline)
                && r.message().contains("Junior animator") && r.message().contains("closes tomorrow")
                && r.link().equals("/opportunities/" + soon)));
        assertNotNull(a.getRemindedAt());
        assertNull(b.getRemindedAt());
        assertNull(c.getRemindedAt());
    }

    @Test
    void peopleWhoAlreadyActedAreNotRemindedAndClosedOnesAreSkipped() {
        UUID ines = UUID.randomUUID(), challenge = UUID.randomUUID(), closed = UUID.randomUUID();
        SavedItem done = item(SavedKind.CHALLENGE, ines, challenge);
        SavedItem shut = item(SavedKind.CHALLENGE, ines, closed);
        when(repo.findByKindInAndRemindedAtIsNull(any())).thenReturn(List.of(done, shut));
        when(client.challenges(any())).thenReturn(List.of(
                new DeadlineClient.Deadline(challenge, "Logo sprint", true, today, Set.of(ines)),
                new DeadlineClient.Deadline(closed, "Old sprint", false, today.minusDays(1), Set.of())));

        assertEquals(0, reminders.remind());
        verifyNoInteractions(notifications);
        assertNotNull(done.getRemindedAt(), "acted on, so never asked about again");
        assertNull(shut.getRemindedAt());
    }

    @Test
    void theDayIsKigalisAndTheLastDayCounts() {
        UUID user = UUID.randomUUID(), target = UUID.randomUUID();
        when(repo.findByKindInAndRemindedAtIsNull(any())).thenReturn(List.of(item(SavedKind.CHALLENGE, user, target)));
        when(client.challenges(any())).thenReturn(List.of(
                new DeadlineClient.Deadline(target, "Poster sprint", true, today, Set.of())));

        assertEquals(1, reminders.remind());
        verify(notifications).send(argThat((SendNotificationRequest r) -> r.message().contains("closes today")
                && r.message().contains("submit your proof")));
    }

    @Test
    void aServiceThatCannotAnswerMarksNothing() {
        SavedItem waiting = item(SavedKind.OPPORTUNITY, UUID.randomUUID(), UUID.randomUUID());
        when(repo.findByKindInAndRemindedAtIsNull(any())).thenReturn(List.of(waiting));
        when(client.opportunities(any())).thenThrow(new RuntimeException("down"));

        reminders.run();
        assertNull(waiting.getRemindedAt());
        verifyNoInteractions(notifications);
    }
}

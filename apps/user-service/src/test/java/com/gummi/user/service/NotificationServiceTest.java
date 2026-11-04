package com.gummi.user.service;

import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.Notification;
import com.gummi.user.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();

    private NotificationRepository notifications;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        notifications = mock(NotificationRepository.class);
        service = new NotificationService(notifications);
        when(notifications.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void sendStoresAnUnreadNotification() {
        Notification sent = service.send(new SendNotificationRequest(owner, "  You have an offer  ", "/opportunities/1"));
        assertEquals("You have an offer", sent.getMessage());
        assertNull(sent.getReadAt());
    }

    @Test
    void peopleOnlyMarkTheirOwnAsRead() {
        Notification mine = new Notification(owner, "Hello", "/home");
        UUID id = UUID.randomUUID();
        when(notifications.findById(id)).thenReturn(Optional.of(mine));

        service.markRead(stranger, id);
        assertNull(mine.getReadAt());

        service.markRead(owner, id);
        assertNotNull(mine.getReadAt());
    }

    @Test
    void noIdMarksEverythingRead() {
        service.markRead(owner, null);
        verify(notifications).markAllRead(eq(owner), any());
    }
}

package com.gummi.user.service;

import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.Notification;
import com.gummi.user.repository.NotificationRepository;
import com.gummi.user.dto.NotificationSettingsRequest;
import com.gummi.user.model.Community;
import com.gummi.user.model.NotificationKind;
import com.gummi.user.model.NotificationSettings;
import com.gummi.user.repository.CommunityRepository;
import com.gummi.user.repository.NotificationSettingsRepository;
import org.springframework.test.util.ReflectionTestUtils;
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
    private final java.util.Map<UUID, NotificationSettings> stored = new java.util.HashMap<>();
    private final UUID communityId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        notifications = mock(NotificationRepository.class);
        NotificationSettingsRepository settings = mock(NotificationSettingsRepository.class);
        CommunityRepository communities = mock(CommunityRepository.class);
        service = new NotificationService(notifications, settings, communities);
        when(settings.findById(any())).thenAnswer(c -> Optional.ofNullable(stored.get(c.<UUID>getArgument(0))));
        when(settings.save(any())).thenAnswer(c -> { NotificationSettings n = c.getArgument(0); stored.put(n.getUserId(), n); return n; });
        Community community = new Community(UUID.randomUUID(), "Owner");
        community.describe("Kigali motion", "Motion designers in Kigali sharing work.", null, null, true);
        ReflectionTestUtils.setField(community, "id", communityId);
        when(communities.findById(communityId)).thenReturn(Optional.of(community));
        when(communities.findAllById(any())).thenReturn(java.util.List.of(community));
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

    // ---- Settings ----

    private void set(NotificationKind kind, boolean on) {
        service.update(new NotificationSettingsRequest(owner, kind, on, null, null));
    }

    @Test
    void aSwitchedOffKindArrivesQuietlyButIsKept() {
        set(NotificationKind.WORK, false);
        Notification quiet = service.send(new SendNotificationRequest(owner, "You're shortlisted", "/opportunities/1"));
        assertNotNull(quiet.getReadAt(), "kept, already read");
        assertNull(service.send(new SendNotificationRequest(owner, "Hi", "/messages/2")).getReadAt());
        assertNull(service.send(new SendNotificationRequest(stranger, "Shortlisted", "/opportunities/1")).getReadAt(), "only their own settings");
    }

    @Test
    void safetyNoticesAndPaymentsAlwaysArrive() {
        for (NotificationKind k : NotificationKind.values()) set(k, false);
        assertNull(service.send(new SendNotificationRequest(owner, "Your proof was removed after a review", "/proofs/1", true)).getReadAt());
        assertNull(service.send(new SendNotificationRequest(owner, "Payment received", "/payments/return")).getReadAt());
    }

    @Test
    void mutingOneCommunityLeavesOthersAlone() {
        service.update(new NotificationSettingsRequest(owner, null, null, communityId, true));
        assertNotNull(service.send(new SendNotificationRequest(owner, "Reply", "/communities/" + communityId)).getReadAt());
        assertNull(service.send(new SendNotificationRequest(owner, "Reply", "/communities/" + UUID.randomUUID())).getReadAt());
        assertTrue(service.isCommunityMuted(owner, communityId));
        assertEquals("Kigali motion", service.settings(owner).mutedCommunities().get(0).name());

        service.update(new NotificationSettingsRequest(owner, null, null, communityId, false));
        assertNull(service.send(new SendNotificationRequest(owner, "Reply", "/communities/" + communityId)).getReadAt());
    }

    @Test
    void settingsListEveryKindAndTurningBackOnWorks() {
        set(NotificationKind.TEAMS, false);
        var view = service.settings(owner);
        assertEquals(NotificationKind.values().length, view.kinds().size());
        assertFalse(view.kinds().stream().filter(k -> k.kind().equals("TEAMS")).findFirst().orElseThrow().on());
        set(NotificationKind.TEAMS, true);
        assertNull(service.send(new SendNotificationRequest(owner, "Invite", "/projects/1")).getReadAt());
    }

    @Test
    void kindsMatchWholePathSegmentsOnly() {
        assertEquals(NotificationKind.LEARNING, NotificationKind.of("/training/abc"));
        assertEquals(NotificationKind.PROOFS, NotificationKind.of("/profile/1"));
        assertNull(NotificationKind.of("/profiles-x"));
        assertNull(NotificationKind.of("/payments"));
        assertThrows(IllegalArgumentException.class, () -> service.update(new NotificationSettingsRequest(owner, null, null, UUID.randomUUID(), true)));
    }
}

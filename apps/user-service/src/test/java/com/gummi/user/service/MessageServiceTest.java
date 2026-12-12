package com.gummi.user.service;

import com.gummi.user.dto.ConversationView;
import com.gummi.user.dto.MessageRequest;
import com.gummi.user.model.Conversation;
import com.gummi.user.repository.ConversationRepository;
import com.gummi.user.repository.DirectMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MessageServiceTest {

    private final UUID ines = UUID.randomUUID();
    private final UUID studio = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();

    private ConversationRepository conversations;
    private NotificationService notifications;
    private PeopleClient people;
    private MessageService service;
    private Conversation saved;

    @BeforeEach
    void setUp() {
        conversations = mock(ConversationRepository.class);
        DirectMessageRepository messages = mock(DirectMessageRepository.class);
        people = mock(PeopleClient.class);
        notifications = mock(NotificationService.class);
        service = new MessageService(conversations, messages, people, notifications);

        when(people.nameOf(studio)).thenReturn("Kigali Studio");
        when(people.nameOf(ines)).thenReturn("Ines");
        when(conversations.findByUserAAndUserB(any(), any())).thenAnswer(call -> Optional.ofNullable(saved));
        when(conversations.save(any())).thenAnswer(call -> {
            Conversation c = call.getArgument(0);
            if (c.getId() == null) ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
            return saved = c;
        });
        when(conversations.findById(any())).thenAnswer(call -> Optional.ofNullable(saved));
        when(messages.findByConversationIdOrderByCreatedAtDesc(any(), any())).thenReturn(new java.util.ArrayList<>());
    }

    private MessageRequest from(UUID who, String name, UUID to, String body) {
        return new MessageRequest(who, name, "MEMBER", to, body, null);
    }

    @Test
    void anyoneCanWriteToAnyone() {
        ConversationView view = service.start(from(studio, "Kigali Studio", ines, "We'd like you for a project."));
        assertEquals("Ines", view.otherName());
        assertTrue(saved.isUnreadFor(ines));
    }

    @Test
    void writingAgainUsesTheSameConversation() {
        service.start(from(studio, "Kigali Studio", ines, "Hello."));
        Conversation first = saved;
        service.start(from(ines, "Ines", studio, "Hello back."));
        assertSame(first, saved);
        verify(conversations, times(1)).countByStartedByAndCreatedAtAfter(any(), any());
    }

    @Test
    void noMessagingYourself() {
        assertThrows(IllegalArgumentException.class, () -> service.start(from(ines, "Ines", ines, "Me")));
    }

    @Test
    void newConversationsAreLimitedPerDay() {
        when(conversations.countByStartedByAndCreatedAtAfter(any(), any())).thenReturn((long) MessageService.NEW_CONVERSATIONS_PER_DAY);
        assertThrows(IllegalArgumentException.class, () -> service.start(from(studio, "Kigali Studio", ines, "Hi")));
    }

    @Test
    void aBlockedPersonCantWrite() {
        service.start(from(studio, "Kigali Studio", ines, "Hi"));
        service.block(saved.getId(), new MessageRequest(ines, "Ines", "MEMBER", null, null, true));
        assertThrows(IllegalArgumentException.class, () -> service.reply(saved.getId(), from(studio, "Kigali Studio", null, "Again")));
    }

    @Test
    void outsidersCantRead() {
        service.start(from(studio, "Kigali Studio", ines, "Hi"));
        assertThrows(IllegalArgumentException.class, () -> service.open(saved.getId(), stranger));
    }

    @Test
    void oneNotificationUntilTheyRead() {
        service.start(from(studio, "Kigali Studio", ines, "One"));
        service.reply(saved.getId(), from(studio, "Kigali Studio", null, "Two"));
        service.reply(saved.getId(), from(studio, "Kigali Studio", null, "Three"));
        verify(notifications, times(1)).send(any());

        service.open(saved.getId(), ines);
        service.reply(saved.getId(), from(studio, "Kigali Studio", null, "Four"));
        verify(notifications, times(2)).send(any());
    }

    @Test
    void readingClearsUnread() {
        service.start(from(studio, "Kigali Studio", ines, "Hi"));
        when(conversations.findForUser(ines)).thenReturn(List.of(saved));
        assertEquals(1, service.unread(ines));
        service.open(saved.getId(), ines);
        assertEquals(0, service.unread(ines));
    }
}

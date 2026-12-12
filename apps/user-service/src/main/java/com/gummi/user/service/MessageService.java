package com.gummi.user.service;

import com.gummi.user.dto.ConversationView;
import com.gummi.user.dto.MessageRequest;
import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.Conversation;
import com.gummi.user.model.DirectMessage;
import com.gummi.user.repository.ConversationRepository;
import com.gummi.user.repository.DirectMessageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Direct messages between two people. Anyone signed in can write to anyone, which is the point
 * for people without connections, so starting conversations is limited per day and anyone can
 * block someone who bothers them.
 */
@Service
public class MessageService {

    static final int NEW_CONVERSATIONS_PER_DAY = 10;
    private static final int SHOWN = 200;

    private final ConversationRepository conversations;
    private final DirectMessageRepository messages;
    private final PeopleClient people;
    private final NotificationService notifications;

    public MessageService(
            ConversationRepository conversations,
            DirectMessageRepository messages,
            PeopleClient people,
            NotificationService notifications
    ) {
        this.conversations = conversations;
        this.messages = messages;
        this.people = people;
        this.notifications = notifications;
    }

    public List<ConversationView> list(UUID userId) {
        return conversations.findForUser(userId).stream().map(c -> view(c, userId, List.of())).toList();
    }

    public long unread(UUID userId) {
        return conversations.findForUser(userId).stream().filter(c -> c.isUnreadFor(userId)).count();
    }

    /** Writes to someone: in the conversation you already have with them, or a new one. */
    @Transactional
    public ConversationView start(MessageRequest request) {
        UUID me = request.actorId();
        UUID to = request.toUserId();
        if (to == null) throw new IllegalArgumentException("Choose who to write to.");
        if (to.equals(me)) throw new IllegalArgumentException("You can't message yourself.");
        UUID[] pair = Conversation.pair(me, to);
        Conversation conversation = conversations.findByUserAAndUserB(pair[0], pair[1]).orElse(null);
        if (conversation == null) {
            String theirName = people.nameOf(to);
            if (theirName == null) throw new IllegalArgumentException("We couldn't find that person.");
            if (conversations.countByStartedByAndCreatedAtAfter(me, Instant.now().minus(Duration.ofDays(1))) >= NEW_CONVERSATIONS_PER_DAY) {
                throw new IllegalArgumentException("You've started " + NEW_CONVERSATIONS_PER_DAY
                        + " conversations today. You can start more tomorrow.");
            }
            conversation = conversations.save(new Conversation(me, name(request), to, theirName, me));
        }
        return send(conversation, request);
    }

    @Transactional
    public ConversationView reply(UUID conversationId, MessageRequest request) {
        return send(involving(conversationId, request.actorId()), request);
    }

    /** Reading a conversation marks it read. */
    @Transactional
    public ConversationView open(UUID conversationId, UUID userId) {
        Conversation conversation = involving(conversationId, userId);
        conversation.markRead(userId, Instant.now());
        conversations.save(conversation);
        List<DirectMessage> recent = messages.findByConversationIdOrderByCreatedAtDesc(conversationId, PageRequest.of(0, SHOWN));
        return view(conversation, userId, recent.reversed());
    }

    @Transactional
    public ConversationView block(UUID conversationId, MessageRequest request) {
        Conversation conversation = involving(conversationId, request.actorId());
        conversation.setBlocked(request.actorId(), Boolean.TRUE.equals(request.blocked()));
        conversations.save(conversation);
        return open(conversationId, request.actorId());
    }

    private ConversationView send(Conversation conversation, MessageRequest request) {
        UUID me = request.actorId();
        String body = request.body() == null ? "" : request.body().trim();
        if (body.isEmpty()) throw new IllegalArgumentException("Write a message first.");
        if (conversation.isBlockedBy(me)) throw new IllegalArgumentException("You've blocked this person. Unblock them to write.");
        if (conversation.isBlockedBy(conversation.other(me))) throw new IllegalArgumentException("You can't message this person.");

        conversation.rename(me, name(request));
        Instant now = Instant.now();
        messages.save(new DirectMessage(conversation.getId(), me, body));
        boolean worthTelling = conversation.record(me, body, now);
        conversations.save(conversation);
        if (worthTelling) {
            notifications.send(new SendNotificationRequest(conversation.other(me), name(request) + " sent you a message.",
                    "/messages/" + conversation.getId()));
        }
        return open(conversation.getId(), me);
    }

    private Conversation involving(UUID conversationId, UUID userId) {
        Conversation conversation = conversations.findById(conversationId).orElse(null);
        // Someone outside the conversation learns nothing, not even that it exists.
        if (conversation == null || !conversation.involves(userId)) {
            throw new IllegalArgumentException("We couldn't find that conversation.");
        }
        return conversation;
    }

    private static ConversationView view(Conversation c, UUID userId, List<DirectMessage> shown) {
        return new ConversationView(c.getId(), c.other(userId), c.otherName(userId), c.getPreview(),
                userId.equals(c.getLastSenderId()), c.getLastMessageAt(), c.isUnreadFor(userId),
                c.isBlockedBy(userId), c.isBlockedBy(c.other(userId)),
                shown.stream().map(m -> new ConversationView.Message(m.getId(), m.getSenderId().equals(userId), m.getBody(), m.getCreatedAt())).toList());
    }

    private static String name(MessageRequest request) {
        return request.actorName() == null || request.actorName().isBlank() ? "Gummi member" : request.actorName().trim();
    }
}

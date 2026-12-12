package com.gummi.user.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** One conversation as one of its two people sees it. */
public record ConversationView(
        UUID id,
        UUID otherId,
        String otherName,
        String preview,
        boolean lastFromMe,
        Instant lastMessageAt,
        boolean unread,
        boolean blockedByMe,
        boolean blockedMe,
        List<Message> messages
) {
    public record Message(UUID id, boolean mine, String body, Instant at) {
    }
}

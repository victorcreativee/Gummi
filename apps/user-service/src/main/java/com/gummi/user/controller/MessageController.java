package com.gummi.user.controller;

import com.gummi.user.dto.ConversationView;
import com.gummi.user.dto.MessageRequest;
import com.gummi.user.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everything POSTs so the gateway checks the token: messages are private to the two people. */
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messages;

    public MessageController(MessageService messages) {
        this.messages = messages;
    }

    @PostMapping("/conversations")
    public List<ConversationView> list(@Valid @RequestBody MessageRequest request) {
        return messages.list(request.actorId());
    }

    @PostMapping("/unread")
    public Map<String, Long> unread(@Valid @RequestBody MessageRequest request) {
        return Map.of("unread", messages.unread(request.actorId()));
    }

    @PostMapping("/start")
    public ConversationView start(@Valid @RequestBody MessageRequest request) {
        return messages.start(request);
    }

    @PostMapping("/conversations/{conversationId}/view")
    public ConversationView open(@PathVariable UUID conversationId, @Valid @RequestBody MessageRequest request) {
        return messages.open(conversationId, request.actorId());
    }

    @PostMapping("/conversations/{conversationId}/send")
    public ConversationView reply(@PathVariable UUID conversationId, @Valid @RequestBody MessageRequest request) {
        return messages.reply(conversationId, request);
    }

    @PostMapping("/conversations/{conversationId}/block")
    public ConversationView block(@PathVariable UUID conversationId, @Valid @RequestBody MessageRequest request) {
        return messages.block(conversationId, request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

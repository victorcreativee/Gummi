package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

/** Direct messages. Who is writing always comes from the token, never from the body. */
@RestController
@RequestMapping("/api/messages")
public class MessageProxyController {

    private final RestClient restClient;

    @Value("${gummi.services.user-url}")
    private String userServiceUrl;

    public MessageProxyController(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    @PostMapping({"/conversations", "/unread", "/start", "/conversations/{id}/view", "/conversations/{id}/send", "/conversations/{id}/block"})
    public Object post(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser actor = AuthenticatedUser.from(request);
        Map<String, Object> sent = body == null ? new HashMap<>() : new HashMap<>(body);
        sent.put("actorId", actor.userId());
        sent.put("actorName", actor.name());
        sent.put("actorRole", actor.role());
        return restClient.post()
                .uri(userServiceUrl + request.getRequestURI())
                .contentType(MediaType.APPLICATION_JSON)
                .body(sent)
                .retrieve()
                .body(Object.class);
    }
}

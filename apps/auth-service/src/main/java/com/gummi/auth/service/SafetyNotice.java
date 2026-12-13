package com.gummi.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Tells someone about their account's safety in their notifications. Best effort, in the background. */
@Component
public class SafetyNotice {

    private static final Logger log = LoggerFactory.getLogger(SafetyNotice.class);

    private final RestClient restClient;
    private final String userServiceUrl;
    private final ExecutorService sender = Executors.newVirtualThreadPerTaskExecutor();

    public SafetyNotice(@Value("${gummi.services.user-url:http://localhost:6083}") String userServiceUrl) {
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(1000);
        timeouts.setReadTimeout(3000);
        this.restClient = RestClient.builder().requestFactory(timeouts).build();
        this.userServiceUrl = userServiceUrl;
    }

    /** Safety notices skip notification settings, so they always arrive. */
    public void send(UUID userId, String message, String link) {
        sender.execute(() -> {
            try {
                restClient.post()
                        .uri(userServiceUrl + "/internal/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("userId", userId, "message", message, "link", link, "important", true))
                        .retrieve()
                        .toBodilessEntity();
            } catch (RuntimeException e) {
                log.warn("Could not send a safety notice to {}: {}", userId, e.getMessage());
            }
        });
    }
}

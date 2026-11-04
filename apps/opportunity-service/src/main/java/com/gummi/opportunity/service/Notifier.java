package com.gummi.opportunity.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tells someone that something happened. Best effort: it sends after the change is saved and in
 * the background, so a notification can never fail or slow down the action that caused it.
 */
@Component
public class Notifier {

    private static final Logger log = LoggerFactory.getLogger(Notifier.class);
    private static final int MAX_MESSAGE = 300;

    private final RestClient restClient;
    private final String userServiceUrl;
    private final ExecutorService sender = Executors.newVirtualThreadPerTaskExecutor();

    public Notifier(@Value("${gummi.services.user-url}") String userServiceUrl) {
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(1000);
        timeouts.setReadTimeout(3000);
        this.restClient = RestClient.builder().requestFactory(timeouts).build();
        this.userServiceUrl = userServiceUrl;
    }

    public void send(UUID userId, String message, String link) {
        String text = message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE - 1) + "…" : message;
        Runnable post = () -> sender.execute(() -> post(userId, text, link));

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    post.run();
                }
            });
        } else {
            post.run();
        }
    }

    private void post(UUID userId, String message, String link) {
        try {
            restClient.post()
                    .uri(userServiceUrl + "/internal/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("userId", userId, "message", message, "link", link))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Could not notify {}: {}", userId, e.getMessage());
        }
    }
}

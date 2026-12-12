package com.gummi.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Set;

/**
 * Accounts an admin has suspended. A login token lasts a day, so without this a suspended person
 * could carry on until it ran out. The list is small and refreshed often, and at once after a change.
 */
@Component
@EnableScheduling
public class SuspendedAccounts {

    private static final Logger log = LoggerFactory.getLogger(SuspendedAccounts.class);

    private final RestClient restClient;
    private final String authUrl;
    private volatile Set<String> suspended = Set.of();

    public SuspendedAccounts(RestClient.Builder builder, @Value("${gummi.services.auth-url}") String authUrl) {
        this.restClient = builder.build();
        this.authUrl = authUrl;
    }

    public boolean isSuspended(String userId) {
        return userId != null && suspended.contains(userId);
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 0)
    public void refresh() {
        try {
            List<String> ids = restClient.get().uri(authUrl + "/internal/suspended").retrieve()
                    .body(new ParameterizedTypeReference<List<String>>() {
                    });
            suspended = ids == null ? Set.of() : Set.copyOf(ids);
        } catch (RestClientException e) {
            // Keep the last known list rather than letting everyone back in.
            log.warn("Couldn't refresh suspended accounts: {}", e.getMessage());
        }
    }
}

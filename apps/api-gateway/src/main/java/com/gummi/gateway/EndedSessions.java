package com.gummi.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Date;
import java.util.Map;

/**
 * People who signed out everywhere or changed their password: tokens issued before that moment
 * stop working. Refreshed often, and at once when the change was made through this gateway.
 */
@Component
public class EndedSessions {

    private static final Logger log = LoggerFactory.getLogger(EndedSessions.class);

    private final RestClient restClient;
    private final String authUrl;
    private volatile Map<String, Long> endedAt = Map.of();

    public EndedSessions(RestClient.Builder builder, @Value("${gummi.services.auth-url}") String authUrl) {
        this.restClient = builder.build();
        this.authUrl = authUrl;
    }

    /** A token without an issue time is treated as old. */
    public boolean isEnded(String userId, Date issuedAt) {
        Long cutOff = userId == null ? null : endedAt.get(userId);
        if (cutOff == null) return false;
        return issuedAt == null || issuedAt.getTime() / 1000 < cutOff;
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 0)
    public void refresh() {
        try {
            Map<String, Long> found = restClient.get().uri(authUrl + "/internal/sessions/ended").retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Long>>() {
                    });
            endedAt = found == null ? Map.of() : Map.copyOf(found);
        } catch (RestClientException e) {
            // Keep the last known list rather than letting old tokens back in.
            log.warn("Couldn't refresh ended sessions: {}", e.getMessage());
        }
    }
}

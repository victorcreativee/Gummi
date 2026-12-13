package com.gummi.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Asks the services that own opportunities and challenges when they close, and who already acted. */
@Component
public class DeadlineClient {

    public record Deadline(UUID id, String title, boolean open, LocalDate closesOn, Set<UUID> actedIds) {
    }

    private final RestClient restClient;
    private final String opportunityUrl;
    private final String proofUrl;

    public DeadlineClient(@Value("${gummi.services.opportunity-url}") String opportunityUrl,
                          @Value("${gummi.services.proof-url}") String proofUrl) {
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(2000);
        timeouts.setReadTimeout(8000);
        this.restClient = RestClient.builder().requestFactory(timeouts).build();
        this.opportunityUrl = opportunityUrl;
        this.proofUrl = proofUrl;
    }

    public List<Deadline> opportunities(Collection<UUID> ids) {
        return ask(opportunityUrl + "/internal/opportunities/deadlines", ids);
    }

    public List<Deadline> challenges(Collection<UUID> ids) {
        return ask(proofUrl + "/internal/challenges/deadlines", ids);
    }

    private List<Deadline> ask(String url, Collection<UUID> ids) {
        if (ids.isEmpty()) return List.of();
        List<Deadline> found = restClient.post().uri(url).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("ids", ids)).retrieve()
                .body(new ParameterizedTypeReference<List<Deadline>>() {
                });
        return found == null ? List.of() : found;
    }
}

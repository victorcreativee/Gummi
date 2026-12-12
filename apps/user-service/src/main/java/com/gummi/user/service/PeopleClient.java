package com.gummi.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;
import java.util.UUID;

/** Looks people up in the auth service, which owns accounts. */
@Component
public class PeopleClient {

    private final RestClient restClient;
    private final String authUrl;

    public PeopleClient(RestClient.Builder builder, @Value("${gummi.services.auth-url}") String authUrl) {
        this.restClient = builder.build();
        this.authUrl = authUrl;
    }

    /** Their public name, or null if there's no such person. */
    public String nameOf(UUID userId) {
        try {
            Map<?, ?> person = restClient.get().uri(authUrl + "/api/auth/people/{id}", userId).retrieve().body(Map.class);
            return person == null ? null : String.valueOf(person.get("fullName"));
        } catch (RestClientException e) {
            return null;
        }
    }
}

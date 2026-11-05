package com.gummi.ai.service;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

/**
 * Looks for a private code on the public page of someone's work. Only the owner can put it there.
 * People choose these links, so it opens known public sites only and re-checks every redirect:
 * the server must never be talked into fetching anything inside its own network.
 */
@Component
public class OwnershipChecker {

    static final List<String> SITES = List.of("github.com", "gitlab.com", "bitbucket.org", "github.io", "vercel.app", "netlify.app",
            "youtube.com", "youtu.be", "vimeo.com", "behance.net", "dribbble.com", "artstation.com", "kaggle.com");

    private static final int MOST_REDIRECTS = 3;
    private static final int MOST_BYTES = 4_000_000;

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    static boolean canCheck(String link) {
        try {
            URI uri = URI.create(link.trim());
            String host = uri.getHost();
            if (host == null || !"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null) return false;
            if (uri.getPort() != -1 && uri.getPort() != 443) return false;
            String lower = host.toLowerCase(Locale.ROOT);
            return SITES.stream().anyMatch(site -> lower.equals(site) || lower.endsWith("." + site));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** False if the code isn't there or the page can't be read: not being sure is never a pass. */
    public boolean pageContains(String link, String code) {
        String next = link.trim();
        try {
            for (int hop = 0; hop <= MOST_REDIRECTS; hop++) {
                if (!canCheck(next)) return false;
                HttpRequest request = HttpRequest.newBuilder(URI.create(next))
                        .timeout(Duration.ofSeconds(12))
                        .header("User-Agent", "Mozilla/5.0 (compatible; GummiOwnershipCheck/1.0)")
                        .GET().build();
                HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream body = response.body()) {
                    if (response.statusCode() / 100 == 3) {
                        String location = response.headers().firstValue("location").orElse(null);
                        if (location == null) return false;
                        next = URI.create(next).resolve(location).toString();
                        continue;
                    }
                    if (response.statusCode() != 200) return false;
                    return new String(body.readNBytes(MOST_BYTES), StandardCharsets.UTF_8).contains(code);
                }
            }
            return false;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}

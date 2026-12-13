package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

/**
 * The admin dashboard's only door. Every route checks the admin flag in the token, which the auth
 * service sets from configuration, then calls an internal route that the public can't reach.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminProxyController {

    private final RestClient restClient;
    private final SuspendedAccounts suspendedAccounts;

    @Value("${gummi.services.auth-url}")
    private String authUrl;
    @Value("${gummi.services.user-url}")
    private String userUrl;
    @Value("${gummi.services.proof-url}")
    private String proofUrl;
    @Value("${gummi.services.opportunity-url}")
    private String opportunityUrl;
    @Value("${gummi.services.ai-url}")
    private String aiUrl;
    @Value("${gummi.services.payment-url}")
    private String paymentUrl;
    @Value("${gummi.services.project-url}")
    private String projectUrl;

    public AdminProxyController(RestClient.Builder restClientBuilder, SuspendedAccounts suspendedAccounts) {
        this.restClient = restClientBuilder.build();
        this.suspendedAccounts = suspendedAccounts;
    }

    /** Is the loop moving? Weekly counts for each step, from the services that own them. Never names. */
    @PostMapping("/pulse")
    public Map<String, Object> pulse(HttpServletRequest request) throws InterruptedException {
        requireAdmin(request);
        java.time.Instant now = java.time.Instant.now();
        String since = Pulse.since(now).toString();
        Map<String, String> sources = new java.util.LinkedHashMap<>();
        sources.put("auth", authUrl);
        sources.put("proofs", proofUrl);
        sources.put("evaluator", aiUrl);
        sources.put("opportunities", opportunityUrl);
        sources.put("projects", projectUrl);

        Map<String, java.util.List<java.time.Instant>> times = new java.util.concurrent.ConcurrentHashMap<>();
        java.util.List<String> unavailable = new java.util.concurrent.CopyOnWriteArrayList<>();
        try (var pool = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            sources.forEach((name, url) -> pool.submit(() -> {
                try {
                    Map<String, java.util.List<String>> found = restClient.get()
                            .uri(url + "/internal/pulse?since={since}", since)
                            .retrieve()
                            .body(new org.springframework.core.ParameterizedTypeReference<Map<String, java.util.List<String>>>() {
                            });
                    if (found != null) found.forEach((k, v) -> times.put(k, v.stream().map(java.time.Instant::parse).toList()));
                } catch (RuntimeException e) {
                    unavailable.add(name);
                }
            }));
        }
        return Pulse.build(now, times, java.util.List.copyOf(unavailable));
    }

    @PostMapping("/people")
    public Object people(HttpServletRequest request) {
        return send(request, authUrl + "/internal/admin/people", null);
    }

    @PostMapping("/people/{userId}/suspended")
    public Object suspend(@PathVariable String userId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        AuthenticatedUser admin = requireAdmin(request);
        if (admin.userId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can't suspend yourself.");
        }
        Object result = post(authUrl + "/internal/admin/people/" + userId + "/suspended", body);
        suspendedAccounts.refresh();
        return result;
    }

    @PostMapping("/people/{userId}/remove-expert")
    public Object removeExpert(@PathVariable String userId, HttpServletRequest request) {
        Object result = send(request, authUrl + "/internal/admin/people/" + userId + "/remove-expert", null);
        tell(userId, "Your Expert status was removed after a review. Contact Gummi if you think this is wrong.", "/home");
        return result;
    }

    @PostMapping("/reports")
    public Object reports(HttpServletRequest request) {
        return send(request, userUrl + "/internal/admin/reports", null);
    }

    @PostMapping("/reports/{reportId}/resolve")
    public Object resolve(@PathVariable String reportId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Object result = send(request, userUrl + "/internal/admin/reports/" + reportId + "/resolve", body);
        // Everyone who reported it hears what came of it, without the details of anyone else's case.
        if (result instanceof java.util.List<?> settled) {
            boolean acted = "ACTED".equals(String.valueOf(body.get("status")));
            settled.stream().filter(Map.class::isInstance).map(Map.class::cast).forEach(report -> tell(
                    String.valueOf(report.get("reporterId")),
                    "Thanks for your report about “" + report.get("targetTitle") + "”. "
                            + (acted ? "We looked into it and took action." : "We looked into it and didn't find a problem."),
                    "/home"));
        }
        return result;
    }

    @PostMapping("/proofs/{proofId}/remove")
    public Object removeProof(@PathVariable String proofId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Object result = send(request, proofUrl + "/internal/admin/proofs/" + proofId + "/remove", body);
        tellOwner(result, "Your proof", reasonOf(body), "/dashboard");
        return result;
    }

    /** Proofs flagged as possible copies, each next to the proof it looks like. */
    @PostMapping("/proofs/flagged")
    public Object flaggedProofs(HttpServletRequest request) {
        return send(request, proofUrl + "/internal/admin/proofs/flagged", null);
    }

    @PostMapping("/proofs/{proofId}/clear-flag")
    public Object clearProofFlag(@PathVariable String proofId, HttpServletRequest request) {
        return send(request, proofUrl + "/internal/admin/proofs/" + proofId + "/clear-flag", null);
    }

    @PostMapping("/services/{serviceId}/remove")
    public Object removeService(@PathVariable String serviceId, HttpServletRequest request) {
        Object result = send(request, opportunityUrl + "/internal/admin/services/" + serviceId + "/remove", null);
        tellOwner(result, "Your service", null, "/services");
        return result;
    }

    @PostMapping("/community-posts/{postId}/remove")
    public Object removeCommunityPost(@PathVariable String postId, HttpServletRequest request) {
        Object result = send(request, userUrl + "/internal/admin/community-posts/" + postId + "/remove", null);
        tellOwner(result, "", null, "/communities");
        return result;
    }

    @PostMapping("/communities/{communityId}/remove")
    public Object removeCommunity(@PathVariable String communityId, HttpServletRequest request) {
        Object result = send(request, userUrl + "/internal/admin/communities/" + communityId + "/remove", null);
        tellOwner(result, "Your community", null, "/communities");
        return result;
    }

    @PostMapping("/payouts")
    public Object payouts(HttpServletRequest request) {
        return send(request, paymentUrl + "/internal/admin/payouts", null);
    }

    @PostMapping("/payouts/{payoutId}/sent")
    public Object payoutSent(@PathVariable String payoutId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        return send(request, paymentUrl + "/internal/admin/payouts/" + payoutId + "/sent", body);
    }

    @PostMapping("/evaluator")
    public Object evaluator(HttpServletRequest request) {
        return send(request, aiUrl + "/internal/admin/evaluator", null);
    }

    @PostMapping("/professional/revoke")
    public Object revoke(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Object result = send(request, aiUrl + "/internal/admin/professional/revoke", body);
        String reason = reasonOf(body);
        tell(String.valueOf(body.get("userId")), "Your Professional status in " + careerName(String.valueOf(body.get("career")))
                + " was removed after a review" + (reason == null ? "" : ": " + reason) + ". Contact Gummi if you think this is wrong.",
                "/professional");
        return result;
    }

    @PostMapping("/questions")
    public Object questions(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return send(request, aiUrl + "/internal/admin/questions", body);
    }

    @PostMapping("/questions/{questionId}/retire")
    public Object retire(@PathVariable String questionId, HttpServletRequest request) {
        return send(request, aiUrl + "/internal/admin/questions/" + questionId + "/retire", null);
    }

    private void tellOwner(Object result, String what, String reason, String link) {
        if (!(result instanceof Map<?, ?> removed) || removed.get("ownerId") == null) return;
        String thing = what.isEmpty() ? String.valueOf(removed.get("title")) : what + " “" + removed.get("title") + "”";
        tell(String.valueOf(removed.get("ownerId")), capitalised(thing) + " was removed after a review"
                + (reason == null ? "" : ": " + reason) + ". Contact Gummi if you think this is wrong.", link);
    }

    /** Best effort: a notice that can't be sent never undoes the action. */
    private void tell(String userId, String message, String link) {
        try {
            restClient.post().uri(userUrl + "/internal/notifications").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("userId", userId, "message", message.length() > 300 ? message.substring(0, 299) + "…" : message, "link", link,
                            "important", true))
                    .retrieve().toBodilessEntity();
        } catch (RuntimeException ignored) {
            // The action already happened; the dashboard shows it either way.
        }
    }

    private static String reasonOf(Map<String, Object> body) {
        Object reason = body == null ? null : body.get("reason");
        return reason == null || String.valueOf(reason).isBlank() ? null : String.valueOf(reason).trim();
    }

    private static String capitalised(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String careerName(String career) {
        return switch (career) {
            case "SOFTWARE_ENGINEERING" -> "Software Engineering";
            case "WEB_MOBILE_DEVELOPMENT" -> "Web & Mobile Development";
            case "CREATIVE_DESIGN" -> "Creative & Visual Design";
            case "GRAPHIC_DESIGN" -> "Graphic Design";
            case "FILM_MAKING" -> "Film Making";
            case "ANIMATION" -> "Animation";
            case "MOTION_DESIGN" -> "Motion Design";
            case "TECH_SCIENCE" -> "Science & Technology Innovation";
            default -> "this career";
        };
    }

    private Object send(HttpServletRequest request, String url, Map<String, Object> body) {
        requireAdmin(request);
        return post(url, body);
    }

    private Object post(String url, Map<String, Object> body) {
        return restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body == null ? new HashMap<>() : body)
                .retrieve()
                .body(Object.class);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<Map<String, Object>> refused(ResponseStatusException ex) {
        return org.springframework.http.ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("success", false, "message", String.valueOf(ex.getReason())));
    }

    private static AuthenticatedUser requireAdmin(HttpServletRequest request) {
        AuthenticatedUser user = AuthenticatedUser.from(request);
        if (!user.admin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is for the people who run Gummi.");
        }
        return user;
    }
}

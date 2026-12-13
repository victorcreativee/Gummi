package com.gummi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;

/**
 * "Download my data": everything Gummi keeps about the signed-in person, in one JSON file. Each part
 * comes through the same gateway route the app itself uses, so the export can never show more than
 * the person could already see. A part that can't be read is listed rather than failing the whole.
 */
@RestController
public class DataExportController {

    static final int MAX_PER_HOUR = 3;

    private final AccountProxyController account;
    private final UserProxyController users;
    private final NotificationProxyController notifications;
    private final SavedProxyController saved;
    private final ReachProxyController reach;
    private final ProofProxyController proofs;
    private final ProjectProxyController projects;
    private final LearnProxyController learn;
    private final OpportunityProxyController opportunities;
    private final HiringProxyController hiring;
    private final AiProxyController ai;
    private final MessageProxyController messages;
    private final CommunityProxyController communities;
    private final ServiceProxyController services;
    private final VentureProxyController ventures;
    private final PaymentProxyController payments;

    private final Map<String, Deque<Instant>> recent = new ConcurrentHashMap<>();
    private final Clock clock = Clock.systemUTC();

    public DataExportController(AccountProxyController account, UserProxyController users,
                                NotificationProxyController notifications, SavedProxyController saved,
                                ReachProxyController reach, ProofProxyController proofs,
                                ProjectProxyController projects, LearnProxyController learn,
                                OpportunityProxyController opportunities, HiringProxyController hiring,
                                AiProxyController ai, MessageProxyController messages,
                                CommunityProxyController communities, ServiceProxyController services,
                                VentureProxyController ventures, PaymentProxyController payments) {
        this.account = account;
        this.users = users;
        this.notifications = notifications;
        this.saved = saved;
        this.reach = reach;
        this.proofs = proofs;
        this.projects = projects;
        this.learn = learn;
        this.opportunities = opportunities;
        this.hiring = hiring;
        this.ai = ai;
        this.messages = messages;
        this.communities = communities;
        this.services = services;
        this.ventures = ventures;
        this.payments = payments;
    }

    @PostMapping("/api/account/export")
    public ResponseEntity<Map<String, Object>> export(HttpServletRequest request) throws InterruptedException {
        String me = AuthenticatedUser.from(request).userId();
        if (!allow(me)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("success", false,
                    "message", "You've downloaded your data " + MAX_PER_HOUR + " times this hour. Try again later."));
        }

        Map<String, Supplier<Object>> parts = new LinkedHashMap<>();
        parts.put("account", () -> account.me(request));
        parts.put("profile", () -> users.getProfile(me));
        parts.put("proofs", () -> proofs.getUserProofs(me));
        parts.put("professionalStanding", () -> ai.myProfessionalStanding(request));
        parts.put("skillEvaluation", () -> ai.mySkillEvaluation(request));
        parts.put("projects", () -> projects.getUserProjects(me));
        parts.put("collaborationRecord", () -> projects.getCollaboration(me));
        parts.put("ventures", () -> ventures.mineLists(at(request, "/api/ventures/mine")));
        parts.put("venturesWatching", () -> ventures.mineLists(at(request, "/api/ventures/watching")));
        parts.put("learningSessions", () -> learn.getUserSessions(me));
        parts.put("learningPaths", () -> learn.myPaths(null, request));
        parts.put("mentoring", () -> learn.myMentoring(request));
        parts.put("applications", () -> opportunities.getMyApplications(request));
        parts.put("opportunityAlerts", () -> opportunities.alerts(request));
        parts.put("hiringLists", () -> hiring.mine(request));
        parts.put("serviceRequests", () -> services.post(null, at(request, "/api/services/requests/mine")));
        parts.put("communities", () -> communities.post(null, at(request, "/api/communities/mine")));
        parts.put("conversations", () -> messages.post(null, at(request, "/api/messages/conversations")));
        parts.put("notifications", () -> notifications.feed(request));
        parts.put("notificationSettings", () -> notifications.settings(request));
        parts.put("saved", () -> saved.mine(request));
        parts.put("reach", () -> reach.mine(request));
        parts.put("payments", () -> payments.post(null, at(request, "/api/payments/mine")));

        Map<String, Future<Object>> running = new LinkedHashMap<>();
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            parts.forEach((name, part) -> running.put(name, pool.submit(part::get)));

            Map<String, Object> data = new LinkedHashMap<>();
            List<String> unavailable = new ArrayList<>();
            for (Map.Entry<String, Future<Object>> e : running.entrySet()) {
                try {
                    data.put(e.getKey(), e.getValue().get(30, TimeUnit.SECONDS));
                } catch (ExecutionException ex) {
                    // A part that isn't for this role (say, hiring lists for a Member) is left out, not reported.
                    if (!(ex.getCause() instanceof HttpClientErrorException.Forbidden)) unavailable.add(e.getKey());
                } catch (TimeoutException ex) {
                    unavailable.add(e.getKey());
                }
            }

            Map<String, Object> export = new LinkedHashMap<>();
            export.put("format", "gummi-export-1");
            export.put("generatedAt", clock.instant().toString());
            export.put("userId", me);
            export.put("about", "Everything GUMMI keeps about you that you can see in the app. Message texts stay "
                    + "in each conversation on GUMMI; this lists your conversations. Your password is never included.");
            export.put("unavailable", unavailable);
            export.put("data", data);
            return ResponseEntity.ok(export);
        }
    }

    /** At most a few exports an hour each: one export asks every service. */
    private boolean allow(String userId) {
        Instant now = clock.instant();
        Deque<Instant> times = recent.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && times.peekFirst().isBefore(now.minus(Duration.ofHours(1)))) times.removeFirst();
            if (times.size() >= MAX_PER_HOUR) return false;
            times.addLast(now);
            return true;
        }
    }

    /** The same request, as if it had been sent to another of the gateway's own routes. */
    private static HttpServletRequest at(HttpServletRequest request, String path) {
        return new HttpServletRequestWrapper(request) {
            @Override
            public String getRequestURI() {
                return path;
            }
        };
    }
}

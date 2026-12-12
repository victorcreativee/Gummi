package com.gummi.user.service;

import com.gummi.user.dto.Reach;
import com.gummi.user.dto.ViewRequest;
import com.gummi.user.model.ProfileView;
import com.gummi.user.repository.ProfileViewRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

/** Counts who looks at people's work, and shows each person their own counts. */
@Service
public class ReachService {

    static final ZoneId KIGALI = ZoneId.of("Africa/Kigali");
    static final int WEEKS = 8;
    private static final Set<String> ROLES = Set.of("MEMBER", "EXPERT", "ORGANIZATION", "PARTNER");

    private final ProfileViewRepository views;
    private final ReachClient client;

    public ReachService(ProfileViewRepository views, ReachClient client) {
        this.views = views;
        this.client = client;
    }

    /** Silent by design: a view that doesn't count is simply dropped. */
    public void record(ViewRequest request) {
        UUID owner = ProfileView.PROFILE.equals(request.kind())
                ? request.objectId()
                : client.proofOwner(request.objectId()).orElse(null);
        if (owner == null || owner.equals(request.actorId())) return;

        String role = ROLES.contains(request.actorRole()) ? request.actorRole() : "MEMBER";
        LocalDate today = LocalDate.now(KIGALI);
        if (views.existsByOwnerIdAndViewerIdAndKindAndObjectIdAndDay(owner, request.actorId(), request.kind(), request.objectId(), today)) return;
        try {
            views.save(new ProfileView(owner, request.actorId(), role, request.kind(), request.objectId(), today));
        } catch (DataIntegrityViolationException raced) {
            // The same view landed twice at once; one is enough.
        }
    }

    public Reach reach(UUID ownerId) {
        LocalDate today = LocalDate.now(KIGALI);
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weeksFrom = monday.minusWeeks(WEEKS - 1);
        LocalDate recentFrom = today.minusDays(29);
        LocalDate beforeFrom = today.minusDays(59);
        List<ProfileView> all = views.findByOwnerIdAndDayGreaterThanEqual(ownerId, weeksFrom.isBefore(beforeFrom) ? weeksFrom : beforeFrom);

        List<ProfileView> recent = all.stream().filter(v -> !v.getDay().isBefore(recentFrom)).toList();
        List<ProfileView> before = all.stream().filter(v -> v.getDay().isBefore(recentFrom) && !v.getDay().isBefore(beforeFrom)).toList();

        Map<String, Integer> byRole = new LinkedHashMap<>();
        for (String role : List.of("ORGANIZATION", "PARTNER", "EXPERT", "MEMBER")) byRole.put(role, 0);
        recent.stream().collect(Collectors.toMap(ProfileView::getViewerId, ProfileView::getViewerRole, (a, b) -> b))
                .values().forEach(role -> byRole.merge(role, 1, Integer::sum));

        List<Reach.Week> weeks = new ArrayList<>();
        for (int i = 0; i < WEEKS; i++) {
            LocalDate start = weeksFrom.plusWeeks(i);
            LocalDate end = start.plusWeeks(1);
            int viewers = (int) all.stream().filter(v -> !v.getDay().isBefore(start) && v.getDay().isBefore(end))
                    .map(ProfileView::getViewerId).distinct().count();
            weeks.add(new Reach.Week(start, viewers));
        }

        List<Reach.ProofCount> topProofs = recent.stream().filter(v -> ProfileView.PROOF.equals(v.getKind()))
                .collect(Collectors.groupingBy(ProfileView::getObjectId, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> new Reach.ProofCount(e.getKey(), e.getValue().intValue()))
                .toList();

        return new Reach(
                profileViewers(recent), profileViewers(before),
                (int) recent.stream().filter(v -> ProfileView.PROOF.equals(v.getKind())).count(),
                (int) before.stream().filter(v -> ProfileView.PROOF.equals(v.getKind())).count(),
                byRole, weeks, topProofs, client.hiring(ownerId));
    }

    private static int profileViewers(List<ProfileView> list) {
        return (int) list.stream().filter(v -> ProfileView.PROFILE.equals(v.getKind())).map(ProfileView::getViewerId).distinct().count();
    }
}

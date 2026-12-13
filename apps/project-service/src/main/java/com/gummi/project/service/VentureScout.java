package com.gummi.project.service;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.ScoutRequests;
import com.gummi.project.model.*;
import com.gummi.project.repository.VentureMemberRepository;
import com.gummi.project.repository.VentureRepository;
import com.gummi.project.repository.VentureUpdateRepository;
import com.gummi.project.repository.VentureWatchRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Startup scouting: founders post progress, and Partners, Organizations and Experts watch the
 * ventures they care about and hear when something moves.
 */
@Service
public class VentureScout {

    static final Set<String> WATCHER_ROLES = Set.of("PARTNER", "ORGANIZATION", "EXPERT");
    static final Duration UPDATE_GAP = Duration.ofHours(24);
    static final int MAX_WATCHING = 100;
    static final int FEED = 30;

    private final VentureRepository ventures;
    private final VentureMemberRepository members;
    private final VentureUpdateRepository updates;
    private final VentureWatchRepository watches;
    private final Notifier notifier;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public VentureScout(VentureRepository ventures, VentureMemberRepository members, VentureUpdateRepository updates,
                        VentureWatchRepository watches, Notifier notifier) {
        this(ventures, members, updates, watches, notifier, Clock.systemUTC());
    }

    VentureScout(VentureRepository ventures, VentureMemberRepository members, VentureUpdateRepository updates,
                 VentureWatchRepository watches, Notifier notifier, Clock clock) {
        this.ventures = ventures;
        this.members = members;
        this.updates = updates;
        this.watches = watches;
        this.notifier = notifier;
        this.clock = clock;
    }

    /** whatever the viewer can do here. watchers is the count, shown to the team only. */
    public record WatchStatus(boolean watching, boolean canWatch, Long watchers) {
    }

    /** One venture on a watcher's scouting page. */
    public record Watched(UUID ventureId, String name, String tagline, VentureStage stage, boolean seekingFunding,
                          Instant since, String latestHeadline, Instant latestAt, int newUpdates) {
    }

    // ---- Updates ----

    public List<VentureUpdate> updates(UUID ventureId) {
        find(ventureId);
        return updates.findByVentureIdOrderByPostedAtDesc(ventureId, PageRequest.of(0, FEED));
    }

    @Transactional
    public VentureUpdate post(UUID ventureId, ScoutRequests.Update request) {
        Venture venture = find(ventureId);
        Actor actor = request.actor();
        if (!onTeam(venture, actor.id())) throw new NotAllowedException("Only the venture's founders can post updates.");
        String headline = request.headline().trim();
        String body = request.body().trim();
        if (headline.length() < 4) throw new NotAllowedException("Give the update a headline people can scan.");
        if (body.length() < 30) throw new NotAllowedException("Say a little more: what happened, and what it means. At least 30 characters.");
        if (updates.existsByVentureIdAndPostedAtAfter(ventureId, clock.instant().minus(UPDATE_GAP))) {
            throw new NotAllowedException("One update a day keeps them worth reading. Post again tomorrow.");
        }
        VentureUpdate saved = updates.save(new VentureUpdate(ventureId, actor.id(), actor.displayName(), headline, body, venture.getStage()));
        String message = "“" + venture.getName() + "” posted an update: " + headline;
        watches.findByVentureId(ventureId).forEach(w -> notifier.send(w.getUserId(), message, "/ventures/" + ventureId + "#updates"));
        return saved;
    }

    /** The author takes their update down, or the lead founder does. */
    @Transactional
    public void remove(UUID ventureId, UUID updateId, Actor actor) {
        Venture venture = find(ventureId);
        VentureUpdate update = updates.findById(updateId).filter(u -> u.getVentureId().equals(ventureId))
                .orElseThrow(() -> new NotFoundException("That update isn't here any more."));
        if (!update.getAuthorId().equals(actor.id()) && !venture.getFounderId().equals(actor.id())) {
            throw new NotAllowedException("Only its author or the lead founder can remove this update.");
        }
        updates.delete(update);
    }

    // ---- Watching ----

    public WatchStatus status(UUID ventureId, Actor actor) {
        Venture venture = find(ventureId);
        boolean team = onTeam(venture, actor.id());
        boolean watching = watches.findByVentureIdAndUserId(ventureId, actor.id()).isPresent();
        return new WatchStatus(watching, !team && WATCHER_ROLES.contains(actor.role()), team ? watches.countByVentureId(ventureId) : null);
    }

    @Transactional
    public WatchStatus watch(UUID ventureId, ScoutRequests.Watch request) {
        Venture venture = find(ventureId);
        Actor actor = request.actor();
        Optional<VentureWatch> existing = watches.findByVentureIdAndUserId(ventureId, actor.id());
        if (!request.watching()) {
            existing.ifPresent(watches::delete);
            return status(ventureId, actor);
        }
        if (existing.isPresent()) return status(ventureId, actor);
        if (!WATCHER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Partners, Organizations and Experts can watch ventures.");
        }
        if (onTeam(venture, actor.id())) throw new NotAllowedException("You're on this venture's team.");
        if (watches.countByUserId(actor.id()) >= MAX_WATCHING) {
            throw new NotAllowedException("You're watching " + MAX_WATCHING + " ventures. Stop watching one first.");
        }
        watches.save(new VentureWatch(ventureId, actor.id()));
        return status(ventureId, actor);
    }

    /** The scouting page. Opening it marks everything as seen. */
    @Transactional
    public List<Watched> watching(Actor actor) {
        List<VentureWatch> mine = watches.findByUserIdOrderBySinceDesc(actor.id());
        if (mine.isEmpty()) return List.of();
        Map<UUID, Venture> byId = ventures.findAllById(mine.stream().map(VentureWatch::getVentureId).toList()).stream()
                .collect(Collectors.toMap(Venture::getId, v -> v));
        Map<UUID, List<VentureUpdate>> posts = updates.findByVentureIdInOrderByPostedAtDesc(byId.keySet()).stream()
                .collect(Collectors.groupingBy(VentureUpdate::getVentureId));
        Instant now = clock.instant();
        List<Watched> result = new ArrayList<>();
        for (VentureWatch w : mine) {
            Venture v = byId.get(w.getVentureId());
            if (v == null) continue;
            List<VentureUpdate> list = posts.getOrDefault(v.getId(), List.of());
            VentureUpdate latest = list.isEmpty() ? null : list.get(0);
            int fresh = (int) list.stream().filter(u -> u.getPostedAt().isAfter(w.getSeenAt())).count();
            result.add(new Watched(v.getId(), v.getName(), v.getTagline(), v.getStage(), v.isSeekingFunding(), w.getSince(),
                    latest == null ? null : latest.getHeadline(), latest == null ? null : latest.getPostedAt(), fresh));
            w.seen(now);
        }
        watches.saveAll(mine);
        result.sort(Comparator.comparingInt(Watched::newUpdates).reversed()
                .thenComparing(Watched::latestAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    /** Called after the founder edits the venture: watchers hear when it reaches a new stage. */
    public void stageChanged(UUID ventureId, VentureStage before) {
        Venture venture = find(ventureId);
        if (venture.getStage() == before) return;
        String stage = switch (venture.getStage()) {
            case PROTOTYPE -> "prototype";
            case LAUNCHED -> "launched";
            case GROWING -> "growing";
        };
        String message = "“" + venture.getName() + "” is now " + stage + ".";
        watches.findByVentureId(ventureId).forEach(w -> notifier.send(w.getUserId(), message, "/ventures/" + ventureId));
    }

    private boolean onTeam(Venture venture, UUID userId) {
        return venture.getFounderId().equals(userId) || members.findByVentureIdAndUserId(venture.getId(), userId)
                .filter(m -> m.getStatus() == VentureMember.Status.ACCEPTED).isPresent();
    }

    private Venture find(UUID ventureId) {
        return ventures.findById(ventureId).orElseThrow(() -> new NotFoundException("We couldn't find that venture."));
    }
}

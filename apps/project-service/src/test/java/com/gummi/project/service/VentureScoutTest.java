package com.gummi.project.service;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.ScoutRequests;
import com.gummi.project.model.*;
import com.gummi.project.repository.VentureMemberRepository;
import com.gummi.project.repository.VentureRepository;
import com.gummi.project.repository.VentureUpdateRepository;
import com.gummi.project.repository.VentureWatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VentureScoutTest {

    private Instant now = Instant.parse("2026-12-12T10:00:00Z");
    private final UUID founder = UUID.randomUUID();
    private final UUID cofounder = UUID.randomUUID();
    private final UUID partner = UUID.randomUUID();
    private final Actor founderActor = new Actor(founder, "Aline", "MEMBER");
    private final Actor partnerActor = new Actor(partner, "Fund", "PARTNER");

    private Venture venture;
    private VentureScout scout;
    private Notifier notifier;
    private final List<VentureUpdate> posted = new ArrayList<>();
    private final List<VentureWatch> watching = new ArrayList<>();
    private final MutableClock clock = new MutableClock();

    @BeforeEach
    void setUp() {
        VentureRepository ventures = mock(VentureRepository.class);
        VentureMemberRepository members = mock(VentureMemberRepository.class);
        VentureUpdateRepository updates = mock(VentureUpdateRepository.class);
        VentureWatchRepository watches = mock(VentureWatchRepository.class);
        notifier = mock(Notifier.class);
        scout = new VentureScout(ventures, members, updates, watches, notifier, clock);

        venture = mock(Venture.class);
        UUID id = UUID.randomUUID();
        when(venture.getId()).thenReturn(id);
        when(venture.getFounderId()).thenReturn(founder);
        when(venture.getName()).thenReturn("Savings Circle");
        when(venture.getStage()).thenReturn(VentureStage.PROTOTYPE);
        when(ventures.findById(id)).thenReturn(Optional.of(venture));
        when(ventures.findAllById(any())).thenReturn(List.of(venture));

        VentureMember co = new VentureMember(id, cofounder, "Brian", "Design", VentureMember.Status.ACCEPTED);
        when(members.findByVentureIdAndUserId(eq(id), any())).thenAnswer(c -> cofounder.equals(c.getArgument(1)) ? Optional.of(co) : Optional.empty());

        when(updates.save(any())).thenAnswer(c -> {
            VentureUpdate u = c.getArgument(0);
            ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(u, "postedAt", clock.instant());
            posted.add(u);
            return u;
        });
        when(updates.existsByVentureIdAndPostedAtAfter(any(), any())).thenAnswer(c ->
                posted.stream().anyMatch(u -> u.getPostedAt().isAfter(c.getArgument(1))));
        when(updates.findByVentureIdInOrderByPostedAtDesc(any())).thenAnswer(c -> {
            List<VentureUpdate> l = new ArrayList<>(posted);
            l.sort(Comparator.comparing(VentureUpdate::getPostedAt).reversed());
            return l;
        });
        when(updates.findById(any())).thenAnswer(c -> posted.stream().filter(u -> u.getId().equals(c.getArgument(0))).findFirst());
        doAnswer(c -> posted.remove((VentureUpdate) c.getArgument(0))).when(updates).delete(any());

        when(watches.save(any())).thenAnswer(c -> { VentureWatch w = c.getArgument(0); ReflectionTestUtils.setField(w, "seenAt", clock.instant()); watching.add(w); return w; });
        when(watches.findByVentureIdAndUserId(any(), any())).thenAnswer(c -> watching.stream().filter(w -> w.getUserId().equals(c.getArgument(1))).findFirst());
        when(watches.findByVentureId(any())).thenAnswer(c -> List.copyOf(watching));
        when(watches.findByUserIdOrderBySinceDesc(any())).thenAnswer(c -> watching.stream().filter(w -> w.getUserId().equals(c.getArgument(0))).toList());
        when(watches.countByVentureId(any())).thenAnswer(c -> (long) watching.size());
        doAnswer(c -> watching.remove((VentureWatch) c.getArgument(0))).when(watches).delete(any());
    }

    private ScoutRequests.Update update(Actor a, String headline) {
        return new ScoutRequests.Update(a.id(), a.name(), a.role(), headline, "We signed three savings groups in Musanze and learned what they need.");
    }

    private ScoutRequests.Watch watch(Actor a, boolean on) {
        return new ScoutRequests.Watch(a.id(), a.name(), a.role(), on);
    }

    @Test
    void onlyTheTeamPostsAndOncePerDay() {
        assertThrows(NotAllowedException.class, () -> scout.post(venture.getId(), update(partnerActor, "Big news")));
        scout.post(venture.getId(), update(new Actor(cofounder, "Brian", "MEMBER"), "First pilots"));
        var error = assertThrows(NotAllowedException.class, () -> scout.post(venture.getId(), update(founderActor, "Again")));
        assertTrue(error.getMessage().contains("tomorrow"));
        clock.advance(Duration.ofHours(25));
        assertNotNull(scout.post(venture.getId(), update(founderActor, "Second month")));
    }

    @Test
    void watchersHearAboutUpdatesAndStageChanges() {
        scout.watch(venture.getId(), watch(partnerActor, true));
        scout.post(venture.getId(), update(founderActor, "First 100 users"));
        verify(notifier).send(eq(partner), contains("First 100 users"), contains("#updates"));

        when(venture.getStage()).thenReturn(VentureStage.LAUNCHED);
        scout.stageChanged(venture.getId(), VentureStage.PROTOTYPE);
        verify(notifier).send(eq(partner), contains("is now launched"), any());
        scout.stageChanged(venture.getId(), VentureStage.LAUNCHED);
        verifyNoMoreInteractions(notifier);
    }

    @Test
    void membersAndTheTeamCantWatchButCanAlwaysStop() {
        assertThrows(NotAllowedException.class, () -> scout.watch(venture.getId(), watch(new Actor(UUID.randomUUID(), "M", "MEMBER"), true)));
        assertThrows(NotAllowedException.class, () -> scout.watch(venture.getId(), watch(new Actor(founder, "A", "EXPERT"), true)));
        assertTrue(scout.watch(venture.getId(), watch(partnerActor, true)).watching());
        assertFalse(scout.watch(venture.getId(), watch(partnerActor, false)).watching());
    }

    @Test
    void theTeamSeesHowManyWatchButNotWho() {
        scout.watch(venture.getId(), watch(partnerActor, true));
        assertEquals(1L, scout.status(venture.getId(), founderActor).watchers());
        assertNull(scout.status(venture.getId(), partnerActor).watchers());
        assertFalse(scout.status(venture.getId(), founderActor).canWatch());
    }

    @Test
    void theScoutingPageCountsNewUpdatesThenMarksThemSeen() {
        scout.watch(venture.getId(), watch(partnerActor, true));
        clock.advance(Duration.ofHours(1));
        scout.post(venture.getId(), update(founderActor, "Pilot results"));
        var first = scout.watching(partnerActor).get(0);
        assertEquals(1, first.newUpdates());
        assertEquals("Pilot results", first.latestHeadline());
        assertEquals(0, scout.watching(partnerActor).get(0).newUpdates());
    }

    @Test
    void onlyTheAuthorOrLeadFounderRemovesAnUpdate() {
        VentureUpdate u = scout.post(venture.getId(), update(new Actor(cofounder, "Brian", "MEMBER"), "Hiring a designer"));
        assertThrows(NotAllowedException.class, () -> scout.remove(venture.getId(), u.getId(), partnerActor));
        scout.remove(venture.getId(), u.getId(), founderActor);
        assertTrue(posted.isEmpty());
    }

    /** A clock the test can move forward. */
    private class MutableClock extends Clock {
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return now; }
        void advance(Duration d) { now = now.plus(d); }
    }
}

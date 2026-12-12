package com.gummi.user.service;

import com.gummi.user.dto.Reach;
import com.gummi.user.dto.ViewRequest;
import com.gummi.user.model.ProfileView;
import com.gummi.user.repository.ProfileViewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReachServiceTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID proof = UUID.randomUUID();
    private final UUID studio = UUID.randomUUID();
    private final UUID expert = UUID.randomUUID();

    private ProfileViewRepository views;
    private ReachClient client;
    private ReachService service;
    private final List<ProfileView> stored = new ArrayList<>();

    @BeforeEach
    void setUp() {
        views = mock(ProfileViewRepository.class);
        client = mock(ReachClient.class);
        service = new ReachService(views, client);
        when(client.proofOwner(proof)).thenReturn(Optional.of(owner));
        when(client.proofOwner(argThatNot(proof))).thenReturn(Optional.empty());
        when(views.save(any())).thenAnswer(c -> {
            stored.add(c.getArgument(0));
            return c.getArgument(0);
        });
        when(views.existsByOwnerIdAndViewerIdAndKindAndObjectIdAndDay(any(), any(), any(), any(), any())).thenAnswer(c ->
                stored.stream().anyMatch(v -> v.getOwnerId().equals(c.getArgument(0)) && v.getViewerId().equals(c.getArgument(1))
                        && v.getKind().equals(c.getArgument(2)) && v.getObjectId().equals(c.getArgument(3)) && v.getDay().equals(c.getArgument(4))));
        when(views.findByOwnerIdAndDayGreaterThanEqual(any(), any())).thenAnswer(c -> stored);
    }

    private static UUID argThatNot(UUID id) {
        return org.mockito.ArgumentMatchers.argThat(x -> x != null && !x.equals(id));
    }

    private ViewRequest view(UUID who, String role, String kind, UUID object) {
        return new ViewRequest(who, "Someone", role, kind, object);
    }

    @Test
    void lookingAtYourOwnWorkDoesntCount() {
        service.record(view(owner, "MEMBER", ProfileView.PROFILE, owner));
        service.record(view(owner, "MEMBER", ProfileView.PROOF, proof));
        assertTrue(stored.isEmpty());
    }

    @Test
    void aViewerCountsOncePerPagePerDay() {
        service.record(view(studio, "ORGANIZATION", ProfileView.PROFILE, owner));
        service.record(view(studio, "ORGANIZATION", ProfileView.PROFILE, owner));
        service.record(view(studio, "ORGANIZATION", ProfileView.PROOF, proof));
        assertEquals(2, stored.size());
    }

    @Test
    void proofViewsGoToTheProofsRealOwnerAndUnknownProofsAreDropped() {
        service.record(view(studio, "ORGANIZATION", ProfileView.PROOF, proof));
        service.record(view(studio, "ORGANIZATION", ProfileView.PROOF, UUID.randomUUID()));
        assertEquals(1, stored.size());
        assertEquals(owner, stored.get(0).getOwnerId());
    }

    @Test
    void reachCountsPeopleByRoleWithoutNamingThem() {
        when(client.hiring(owner)).thenReturn(new Reach.Hiring(2, 1, 0));
        service.record(view(studio, "ORGANIZATION", ProfileView.PROFILE, owner));
        service.record(view(studio, "ORGANIZATION", ProfileView.PROOF, proof));
        service.record(view(expert, "EXPERT", ProfileView.PROOF, proof));
        service.record(view(UUID.randomUUID(), "ADMIN?", ProfileView.PROFILE, owner));

        Reach reach = service.reach(owner);
        assertEquals(2, reach.profileViewers());
        assertEquals(2, reach.proofViews());
        assertEquals(1, reach.viewersByRole().get("ORGANIZATION"));
        assertEquals(1, reach.viewersByRole().get("EXPERT"));
        assertEquals(1, reach.viewersByRole().get("MEMBER"), "Unknown roles count as members");
        assertEquals(proof, reach.topProofs().get(0).proofId());
        assertEquals(2, reach.topProofs().get(0).views());
        assertEquals(ReachService.WEEKS, reach.weeks().size());
        assertEquals(3, reach.weeks().get(ReachService.WEEKS - 1).viewers());
        assertEquals(2, reach.hiring().shortlistedBy());
    }

    @Test
    void olderViewsFallIntoThePreviousWindow() {
        stored.add(new ProfileView(owner, studio, "ORGANIZATION", ProfileView.PROFILE, owner, LocalDate.now(ReachService.KIGALI).minusDays(40)));
        Reach reach = service.reach(owner);
        assertEquals(0, reach.profileViewers());
        assertEquals(1, reach.profileViewersBefore());
        assertEquals(0, reach.viewersByRole().get("ORGANIZATION"));
    }
}

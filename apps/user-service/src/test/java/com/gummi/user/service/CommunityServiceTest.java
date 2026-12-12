package com.gummi.user.service;

import com.gummi.user.dto.CommunityRequest;
import com.gummi.user.dto.ManageRequest;
import com.gummi.user.model.CommunityBan;
import com.gummi.user.repository.CommunityBanRepository;
import com.gummi.user.model.Community;
import com.gummi.user.model.CommunityMember;
import com.gummi.user.model.CommunityPost;
import com.gummi.user.repository.CommunityMemberRepository;
import com.gummi.user.repository.CommunityPostRepository;
import com.gummi.user.repository.CommunityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CommunityServiceTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID member = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    private CommunityRepository communities;
    private ProfessionalClient professionals;
    private CommunityService service;
    private final Map<String, CommunityMember> memberships = new HashMap<>();
    private final Map<UUID, CommunityPost> postsById = new HashMap<>();
    private Community saved;
    private final List<CommunityBan> banList = new ArrayList<>();
    private CommunityPostRepository postRepo;

    @BeforeEach
    void setUp() {
        communities = mock(CommunityRepository.class);
        CommunityMemberRepository members = mock(CommunityMemberRepository.class);
        CommunityPostRepository posts = mock(CommunityPostRepository.class);
        professionals = mock(ProfessionalClient.class);
        postRepo = posts;
        CommunityBanRepository bans = mock(CommunityBanRepository.class);
        service = new CommunityService(communities, members, posts, professionals, mock(NotificationService.class), bans);
        when(bans.save(any())).thenAnswer(c -> { banList.add(c.getArgument(0)); return c.getArgument(0); });
        when(bans.existsByCommunityIdAndUserId(any(), any())).thenAnswer(c -> banList.stream().anyMatch(b -> b.getUserId().equals(c.getArgument(1))));
        when(bans.findByCommunityIdAndUserId(any(), any())).thenAnswer(c -> banList.stream().filter(b -> b.getUserId().equals(c.getArgument(1))).findFirst());
        doAnswer(c -> banList.remove((CommunityBan) c.getArgument(0))).when(bans).delete(any());
        when(bans.findByCommunityIdOrderByBannedAtDesc(any())).thenAnswer(c -> List.copyOf(banList));
        when(posts.findByCommunityIdAndPinnedAtNotNullAndRemovedFalseOrderByPinnedAtDesc(any())).thenAnswer(c -> postsById.values().stream()
                .filter(p -> p.getPinnedAt() != null && !p.isRemoved()).toList());

        when(communities.save(any())).thenAnswer(call -> {
            Community c = call.getArgument(0);
            if (c.getId() == null) ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
            return saved = c;
        });
        when(communities.findById(any())).thenAnswer(call -> Optional.ofNullable(saved));
        when(members.save(any())).thenAnswer(call -> {
            CommunityMember m = call.getArgument(0);
            memberships.put(m.getUserId().toString(), m);
            return m;
        });
        doAnswer(call -> memberships.remove(((CommunityMember) call.getArgument(0)).getUserId().toString())).when(members).delete(any());
        when(members.findByCommunityIdAndUserId(any(), any())).thenAnswer(call -> Optional.ofNullable(memberships.get(call.getArgument(1).toString())));
        when(members.findByCommunityIdAndStatusOrderByJoinedAtAsc(any(), any())).thenAnswer(c -> memberships.values().stream()
                .filter(m -> m.getStatus() == c.getArgument(1)).toList());
        when(posts.save(any())).thenAnswer(call -> {
            CommunityPost p = call.getArgument(0);
            if (p.getId() == null) ReflectionTestUtils.setField(p, "id", UUID.randomUUID());
            postsById.put(p.getId(), p);
            return p;
        });
        when(posts.findById(any())).thenAnswer(call -> Optional.ofNullable(postsById.get(call.<UUID>getArgument(0))));
        when(posts.findByCommunityIdAndParentIdIsNullAndRemovedFalseOrderByCreatedAtDesc(any(), any())).thenReturn(List.of());
    }

    private CommunityRequest as(UUID who, String role) {
        return new CommunityRequest(who, "Person", role, "Kigali motion designers", "Motion designers in Kigali sharing work and jobs.",
                "MOTION_DESIGN", "Kigali", true, "Hello everyone, here is my reel.", null, null, null);
    }

    private CommunityRequest closed(UUID who) {
        return new CommunityRequest(who, "Studio", "ORGANIZATION", "Studio staff", "A private group for our design team to learn together.",
                null, null, false, null, null, null, null);
    }

    @Test
    void aProfessionalStartsACommunity() {
        when(professionals.careersOf(owner)).thenReturn(List.of("MOTION_DESIGN"));
        assertNotNull(service.create(as(owner, "MEMBER")));
    }

    @Test
    void aFreeMemberCant() {
        when(professionals.careersOf(owner)).thenReturn(List.of());
        assertThrows(IllegalArgumentException.class, () -> service.create(as(owner, "MEMBER")));
    }

    @Test
    void anyoneJoinsAnOpenCommunityAndPosts() {
        service.create(as(owner, "EXPERT"));
        service.join(saved.getId(), as(member, "MEMBER"));
        assertDoesNotThrow(() -> service.post(saved.getId(), as(member, "MEMBER")));
    }

    @Test
    void outsidersCantPost() {
        service.create(as(owner, "EXPERT"));
        assertThrows(IllegalArgumentException.class, () -> service.post(saved.getId(), as(other, "MEMBER")));
    }

    @Test
    void aClosedCommunityWaitsForTheOwner() {
        service.create(closed(owner));
        service.join(saved.getId(), as(member, "MEMBER"));
        assertEquals("REQUESTED", memberships.get(member.toString()).getStatus().name());
        assertThrows(IllegalArgumentException.class, () -> service.post(saved.getId(), as(member, "MEMBER")));

        CommunityRequest approve = new CommunityRequest(owner, "Studio", "ORGANIZATION", null, null, null, null, null, null, null, null, member);
        service.decide(saved.getId(), approve, true);
        assertEquals("ACTIVE", memberships.get(member.toString()).getStatus().name());
    }

    @Test
    void onlyTheOwnerApproves() {
        service.create(closed(owner));
        service.join(saved.getId(), as(member, "MEMBER"));
        CommunityRequest sneaky = new CommunityRequest(other, "X", "MEMBER", null, null, null, null, null, null, null, null, member);
        assertThrows(IllegalArgumentException.class, () -> service.decide(saved.getId(), sneaky, true));
    }

    @Test
    void theOwnerCanRemoveAnyPostAndOthersOnlyTheirOwn() {
        service.create(as(owner, "EXPERT"));
        service.join(saved.getId(), as(member, "MEMBER"));
        service.join(saved.getId(), as(other, "MEMBER"));
        service.post(saved.getId(), as(member, "MEMBER"));
        UUID postId = postsById.keySet().iterator().next();

        assertThrows(IllegalArgumentException.class, () -> service.removePost(saved.getId(), postId, other));
        service.removePost(saved.getId(), postId, owner);
        assertTrue(postsById.get(postId).isRemoved());
    }

    @Test
    void theOwnerCantLeave() {
        service.create(as(owner, "EXPERT"));
        assertThrows(IllegalArgumentException.class, () -> service.leave(saved.getId(), as(owner, "EXPERT")));
    }

    // ---- Running a community ----

    private UUID openCommunityWith(UUID... people) {
        when(professionals.careersOf(owner)).thenReturn(List.of("MOTION_DESIGN"));
        UUID id = service.create(as(owner, "MEMBER")).getId();
        for (UUID p : people) service.join(id, as(p, "MEMBER"));
        return id;
    }

    private ManageRequest manage(UUID actor, UUID user, Boolean ban) {
        return new ManageRequest(actor, "Person", "MEMBER", user, null, ban);
    }

    @Test
    void onlyTheOwnerAppointsModeratorsAndThereAreAtMostThree() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        UUID id = openCommunityWith(member, a, b, c);
        assertThrows(IllegalArgumentException.class, () -> service.setModerator(id, manage(member, a, null), true));
        service.setModerator(id, manage(owner, member, null), true);
        service.setModerator(id, manage(owner, a, null), true);
        service.setModerator(id, manage(owner, b, null), true);
        var error = assertThrows(IllegalArgumentException.class, () -> service.setModerator(id, manage(owner, c, null), true));
        assertTrue(error.getMessage().contains("up to 3"));
        assertTrue(service.view(id, member).moderator());
        assertNotNull(service.view(id, member).insights());
        assertNull(service.view(id, c).insights());
    }

    @Test
    void moderatorsRemoveMembersButNotOtherModeratorsOrTheOwner() {
        UUID mod2 = UUID.randomUUID();
        UUID id = openCommunityWith(member, other, mod2);
        service.setModerator(id, manage(owner, member, null), true);
        service.setModerator(id, manage(owner, mod2, null), true);

        assertThrows(IllegalArgumentException.class, () -> service.removeMember(id, manage(member, owner, null)));
        assertThrows(IllegalArgumentException.class, () -> service.removeMember(id, manage(member, mod2, null)));
        service.removeMember(id, manage(member, other, false));
        assertFalse(memberships.containsKey(other.toString()));
        assertNotNull(service.join(id, as(other, "MEMBER")), "Removed without a ban, they can come back");
    }

    @Test
    void aBannedPersonCantRejoinUntilLetBackIn() {
        UUID id = openCommunityWith(other);
        service.removeMember(id, manage(owner, other, true));
        var error = assertThrows(IllegalArgumentException.class, () -> service.join(id, as(other, "MEMBER")));
        assertTrue(error.getMessage().contains("removed"));
        assertEquals("REMOVED", service.view(id, other).myStatus());
        assertEquals(1, service.view(id, owner).banned().size());

        service.unban(id, manage(owner, other, null));
        service.join(id, as(other, "MEMBER"));
        assertTrue(memberships.containsKey(other.toString()));
    }

    @Test
    void upToTwoTopLevelPostsArePinnedByWhoeverRunsIt() {
        UUID id = openCommunityWith(member);
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            service.post(id, as(member, "MEMBER"));
            ids.add(postsById.values().stream().filter(p -> !ids.contains(p.getId())).findFirst().orElseThrow().getId());
        }
        assertThrows(IllegalArgumentException.class, () -> service.pin(id, ids.get(0), member, true));
        service.pin(id, ids.get(0), owner, true);
        service.pin(id, ids.get(1), owner, true);
        var error = assertThrows(IllegalArgumentException.class, () -> service.pin(id, ids.get(2), owner, true));
        assertTrue(error.getMessage().contains("Unpin one"));
        service.pin(id, ids.get(0), owner, false);
        assertNotNull(service.pin(id, ids.get(2), owner, true));
    }

    @Test
    void onlyTheOwnerSetsTheRules() {
        UUID id = openCommunityWith(member);
        service.setModerator(id, manage(owner, member, null), true);
        var asMod = new ManageRequest(member, "M", "MEMBER", null, "Be kind.", null);
        assertThrows(IllegalArgumentException.class, () -> service.setRules(id, asMod));
        service.setRules(id, new ManageRequest(owner, "O", "MEMBER", null, "  Share work, credit others, no spam.  ", null));
        assertEquals("Share work, credit others, no spam.", saved.getRules());
    }
}

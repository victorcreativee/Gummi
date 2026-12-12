package com.gummi.user.service;

import com.gummi.user.dto.CommunityRequest;
import com.gummi.user.dto.CommunityView;
import com.gummi.user.dto.ManageRequest;
import com.gummi.user.model.CommunityBan;
import com.gummi.user.repository.CommunityBanRepository;
import com.gummi.user.dto.SendNotificationRequest;
import com.gummi.user.model.Community;
import com.gummi.user.model.CommunityMember;
import com.gummi.user.model.CommunityPost;
import com.gummi.user.repository.CommunityMemberRepository;
import com.gummi.user.repository.CommunityPostRepository;
import com.gummi.user.repository.CommunityRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static com.gummi.user.model.CommunityMember.Status.ACTIVE;
import static com.gummi.user.model.CommunityMember.Status.REQUESTED;

/**
 * Communities are started by people who've shown they can do the work, and joined by anyone. Their
 * owners keep them in order; anything that needs more goes to the admin through a report.
 */
@Service
public class CommunityService {

    private static final Set<String> CAREERS = Set.of("SOFTWARE_ENGINEERING", "WEB_MOBILE_DEVELOPMENT", "CREATIVE_DESIGN",
            "GRAPHIC_DESIGN", "FILM_MAKING", "ANIMATION", "MOTION_DESIGN", "TECH_SCIENCE");
    private static final int FEED = 50;
    static final int MAX_MODERATORS = 3;
    static final int MAX_PINNED = 2;

    private final CommunityRepository communities;
    private final CommunityMemberRepository members;
    private final CommunityPostRepository posts;
    private final ProfessionalClient professionals;
    private final NotificationService notifications;
    private final CommunityBanRepository bans;

    public CommunityService(
            CommunityRepository communities,
            CommunityMemberRepository members,
            CommunityPostRepository posts,
            ProfessionalClient professionals,
            NotificationService notifications,
            CommunityBanRepository bans
    ) {
        this.bans = bans;
        this.communities = communities;
        this.members = members;
        this.posts = posts;
        this.professionals = professionals;
        this.notifications = notifications;
    }

    public List<Community> list(String career) {
        return communities.findByRemovedFalseOrderByCreatedAtDesc().stream()
                .filter(c -> career == null || career.equals(c.getCareer()))
                .map(this::counted)
                .toList();
    }

    public List<Community> mine(UUID userId) {
        List<UUID> ids = members.findByUserIdAndStatus(userId, ACTIVE).stream().map(CommunityMember::getCommunityId).toList();
        return ids.isEmpty() ? List.of() : communities.findByIdInAndRemovedFalse(ids).stream().map(this::counted).toList();
    }

    @Transactional
    public Community create(CommunityRequest request) {
        requireCanStart(request);
        String name = text(request.name());
        String description = text(request.description());
        if (name.length() < 3) throw new IllegalArgumentException("Give the community a name.");
        if (description.length() < 20) throw new IllegalArgumentException("Say what the community is for in at least 20 characters.");
        if (request.career() != null && !request.career().isBlank() && !CAREERS.contains(request.career())) {
            throw new IllegalArgumentException("Choose one of the listed careers.");
        }
        Community community = new Community(request.actorId(), name(request));
        community.describe(name, description, request.career(), request.city(), !Boolean.FALSE.equals(request.open()));
        Community saved = communities.save(community);
        members.save(new CommunityMember(saved.getId(), request.actorId(), name(request), ACTIVE));
        return counted(saved);
    }

    /** What the person sees. Closed communities keep their posts for members only. */
    public CommunityView view(UUID communityId, UUID viewerId) {
        Community community = found(communityId);
        CommunityMember me = viewerId == null ? null : members.findByCommunityIdAndUserId(communityId, viewerId).orElse(null);
        boolean active = me != null && me.getStatus() == ACTIVE;
        boolean owner = community.getOwnerId().equals(viewerId);
        boolean moderator = active && me.isModerator();
        boolean manage = owner || moderator;
        List<CommunityView.Post> feed = (community.isOpen() || active) ? feed(communityId, viewerId, manage) : List.of();
        List<CommunityMember> waiting = manage ? members.findByCommunityIdAndStatusOrderByJoinedAtAsc(communityId, REQUESTED) : List.of();
        List<CommunityView.Person> people = members.findByCommunityIdAndStatusOrderByJoinedAtAsc(communityId, ACTIVE).stream()
                .sorted(java.util.Comparator.comparing((CommunityMember m) -> !m.getUserId().equals(community.getOwnerId()))
                        .thenComparing(m -> !m.isModerator()))
                .limit(manage ? 200 : 24).map(CommunityService::person).toList();
        List<CommunityView.Person> banned = manage ? bans.findByCommunityIdOrderByBannedAtDesc(communityId).stream()
                .map(b -> new CommunityView.Person(b.getUserId(), b.getName(), b.getBannedAt(), false)).toList() : List.of();
        CommunityView.Insights insights = null;
        if (manage) {
            Instant since = Instant.now().minus(Duration.ofDays(30));
            insights = new CommunityView.Insights(
                    members.countByCommunityIdAndStatusAndJoinedAtAfter(communityId, ACTIVE, since),
                    posts.countByCommunityIdAndRemovedFalseAndCreatedAtAfter(communityId, since),
                    posts.countPostersSince(communityId, since), waiting.size());
        }
        String status = me == null ? (viewerId != null && bans.existsByCommunityIdAndUserId(communityId, viewerId) ? "REMOVED" : null)
                : me.getStatus().name();
        return new CommunityView(counted(community), status, owner, moderator, feed,
                waiting.stream().map(CommunityService::person).toList(), people, banned, insights);
    }

    @Transactional
    public CommunityView join(UUID communityId, CommunityRequest request) {
        Community community = found(communityId);
        UUID me = request.actorId();
        if (members.findByCommunityIdAndUserId(communityId, me).isPresent()) return view(communityId, me);
        if (bans.existsByCommunityIdAndUserId(communityId, me)) {
            throw new IllegalArgumentException("You were removed from this community, so you can't join it again.");
        }
        members.save(new CommunityMember(communityId, me, name(request), community.isOpen() ? ACTIVE : REQUESTED));
        if (!community.isOpen()) {
            notifications.send(new SendNotificationRequest(community.getOwnerId(),
                    name(request) + " asked to join " + community.getName() + ".", "/communities/" + communityId));
        }
        return view(communityId, me);
    }

    @Transactional
    public CommunityView leave(UUID communityId, CommunityRequest request) {
        Community community = found(communityId);
        if (community.getOwnerId().equals(request.actorId())) {
            throw new IllegalArgumentException("You started this community, so you can't leave it.");
        }
        members.findByCommunityIdAndUserId(communityId, request.actorId()).ifPresent(members::delete);
        return view(communityId, request.actorId());
    }

    /** The owner or a moderator lets someone in, or turns them away. */
    @Transactional
    public CommunityView decide(UUID communityId, CommunityRequest request, boolean approve) {
        Community community = managed(communityId, request.actorId());
        CommunityMember asked = members.findByCommunityIdAndUserId(communityId, request.userId())
                .filter(m -> m.getStatus() == REQUESTED)
                .orElseThrow(() -> new IllegalArgumentException("That request isn't open."));
        if (approve) {
            asked.approve();
            members.save(asked);
            notifications.send(new SendNotificationRequest(asked.getUserId(),
                    "You're in " + community.getName() + ".", "/communities/" + communityId));
        } else {
            members.delete(asked);
        }
        return view(communityId, request.actorId());
    }

    @Transactional
    public CommunityView post(UUID communityId, CommunityRequest request) {
        Community community = found(communityId);
        UUID me = request.actorId();
        boolean active = members.findByCommunityIdAndUserId(communityId, me).filter(m -> m.getStatus() == ACTIVE).isPresent();
        if (!active) throw new IllegalArgumentException("Join the community to post.");
        String body = text(request.body());
        if (body.isEmpty()) throw new IllegalArgumentException("Write something first.");
        String link = text(request.link());
        if (!link.isEmpty() && !link.matches("https?://\\S+")) throw new IllegalArgumentException("The link should start with http:// or https://");

        CommunityPost parent = null;
        if (request.parentId() != null) {
            parent = posts.findById(request.parentId())
                    .filter(p -> p.getCommunityId().equals(communityId) && p.getParentId() == null && !p.isRemoved())
                    .orElseThrow(() -> new IllegalArgumentException("That post isn't here any more."));
        }
        posts.save(new CommunityPost(communityId, request.parentId(), me, name(request), body, link.isEmpty() ? null : link));
        if (parent != null && !parent.getAuthorId().equals(me)) {
            notifications.send(new SendNotificationRequest(parent.getAuthorId(),
                    name(request) + " replied to your post in " + community.getName() + ".", "/communities/" + communityId));
        }
        return view(communityId, me);
    }

    /** Authors take down their own posts; the owner and moderators take down any post in the community. */
    @Transactional
    public CommunityView removePost(UUID communityId, UUID postId, UUID actorId) {
        Community community = found(communityId);
        CommunityPost post = posts.findById(postId).filter(p -> p.getCommunityId().equals(communityId))
                .orElseThrow(() -> new IllegalArgumentException("That post isn't here any more."));
        if (!post.getAuthorId().equals(actorId) && !canManage(community, actorId)) {
            throw new IllegalArgumentException("Only the author, the owner or a moderator can remove this.");
        }
        post.remove();
        posts.save(post);
        return view(communityId, actorId);
    }

    /** The owner writes what members agree to. Empty removes the rules. */
    @Transactional
    public CommunityView setRules(UUID communityId, ManageRequest request) {
        Community community = owned(communityId, request.actorId());
        community.setRules(request.rules());
        communities.save(community);
        return view(communityId, request.actorId());
    }

    /** The owner makes an active member a moderator, or stops them being one. */
    @Transactional
    public CommunityView setModerator(UUID communityId, ManageRequest request, boolean moderator) {
        Community community = owned(communityId, request.actorId());
        CommunityMember member = members.findByCommunityIdAndUserId(communityId, request.userId())
                .filter(m -> m.getStatus() == ACTIVE && !m.getUserId().equals(community.getOwnerId()))
                .orElseThrow(() -> new IllegalArgumentException("Choose someone who's in the community."));
        if (moderator && !member.isModerator()) {
            long current = members.findByCommunityIdAndStatusOrderByJoinedAtAsc(communityId, ACTIVE).stream()
                    .filter(CommunityMember::isModerator).count();
            if (current >= MAX_MODERATORS) {
                throw new IllegalArgumentException("A community has up to " + MAX_MODERATORS + " moderators.");
            }
            notifications.send(new SendNotificationRequest(member.getUserId(),
                    "You're now a moderator of " + community.getName() + ".", "/communities/" + communityId));
        }
        member.setModerator(moderator);
        members.save(member);
        return view(communityId, request.actorId());
    }

    /** The owner or a moderator pins a post to the top, or unpins it. */
    @Transactional
    public CommunityView pin(UUID communityId, UUID postId, UUID actorId, boolean pinned) {
        Community community = managed(communityId, actorId);
        CommunityPost post = posts.findById(postId)
                .filter(p -> p.getCommunityId().equals(communityId) && p.getParentId() == null && !p.isRemoved())
                .orElseThrow(() -> new IllegalArgumentException("That post isn't here any more."));
        if (pinned && post.getPinnedAt() == null
                && posts.findByCommunityIdAndPinnedAtNotNullAndRemovedFalseOrderByPinnedAtDesc(communityId).size() >= MAX_PINNED) {
            throw new IllegalArgumentException("Up to " + MAX_PINNED + " posts can be pinned. Unpin one first.");
        }
        post.pin(pinned);
        posts.save(post);
        return view(community.getId(), actorId);
    }

    /**
     * Takes someone out of the community, and with ban keeps them out. Moderators can remove members,
     * but only the owner can remove a moderator. Nobody removes the owner.
     */
    @Transactional
    public CommunityView removeMember(UUID communityId, ManageRequest request) {
        Community community = managed(communityId, request.actorId());
        if (request.userId() == null || request.userId().equals(community.getOwnerId())) {
            throw new IllegalArgumentException("The owner can't be removed.");
        }
        if (request.userId().equals(request.actorId())) throw new IllegalArgumentException("Leave the community instead.");
        CommunityMember member = members.findByCommunityIdAndUserId(communityId, request.userId())
                .filter(m -> m.getStatus() == ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("They're not in the community."));
        if (member.isModerator() && !community.getOwnerId().equals(request.actorId())) {
            throw new IllegalArgumentException("Only the owner can remove a moderator.");
        }
        members.delete(member);
        boolean ban = Boolean.TRUE.equals(request.ban());
        if (ban && !bans.existsByCommunityIdAndUserId(communityId, member.getUserId())) {
            bans.save(new CommunityBan(communityId, member.getUserId(), member.getName(), request.actorId()));
        }
        notifications.send(new SendNotificationRequest(member.getUserId(), ban
                ? "You were removed from " + community.getName() + " and can't rejoin it."
                : "You were removed from " + community.getName() + ".", "/communities/" + communityId));
        return view(communityId, request.actorId());
    }

    /** Lets a removed person join again. */
    @Transactional
    public CommunityView unban(UUID communityId, ManageRequest request) {
        managed(communityId, request.actorId());
        bans.findByCommunityIdAndUserId(communityId, request.userId()).ifPresent(bans::delete);
        return view(communityId, request.actorId());
    }

    /** For the admin, after a report. */
    @Transactional
    public CommunityPost adminRemovePost(UUID postId) {
        CommunityPost post = posts.findById(postId).orElseThrow(() -> new IllegalArgumentException("We couldn't find that post."));
        post.remove();
        return posts.save(post);
    }

    @Transactional
    public Community adminRemoveCommunity(UUID communityId) {
        Community community = communities.findById(communityId)
                .orElseThrow(() -> new IllegalArgumentException("We couldn't find that community."));
        community.remove();
        return communities.save(community);
    }

    private List<CommunityView.Post> feed(UUID communityId, UUID viewerId, boolean manage) {
        List<CommunityPost> pinned = posts.findByCommunityIdAndPinnedAtNotNullAndRemovedFalseOrderByPinnedAtDesc(communityId);
        List<CommunityPost> top = new ArrayList<>(pinned);
        posts.findByCommunityIdAndParentIdIsNullAndRemovedFalseOrderByCreatedAtDesc(communityId, PageRequest.of(0, FEED)).stream()
                .filter(p -> p.getPinnedAt() == null).forEach(top::add);
        Map<UUID, List<CommunityPost>> replies = top.isEmpty() ? Map.of()
                : posts.findByParentIdInAndRemovedFalseOrderByCreatedAtAsc(top.stream().map(CommunityPost::getId).toList()).stream()
                .collect(Collectors.groupingBy(CommunityPost::getParentId));
        return top.stream().map(p -> post(p, viewerId, manage, replies.getOrDefault(p.getId(), List.of()).stream()
                .map(r -> post(r, viewerId, manage, List.of())).toList())).toList();
    }

    private static CommunityView.Post post(CommunityPost p, UUID viewerId, boolean manage, List<CommunityView.Post> replies) {
        boolean mine = p.getAuthorId().equals(viewerId);
        return new CommunityView.Post(p.getId(), p.getAuthorId(), p.getAuthorName(), p.getBody(), p.getLink(), p.getCreatedAt(),
                mine, mine || manage, p.getPinnedAt() != null, manage && p.getParentId() == null, replies);
    }

    private static CommunityView.Person person(CommunityMember m) {
        return new CommunityView.Person(m.getUserId(), m.getName(), m.getJoinedAt(), m.isModerator());
    }

    /** Started by Professionals, Experts and Organizations: people a group can rely on. */
    private void requireCanStart(CommunityRequest request) {
        String role = request.actorRole();
        if ("EXPERT".equals(role) || "ORGANIZATION".equals(role)) return;
        if ("MEMBER".equals(role) && !professionals.careersOf(request.actorId()).isEmpty()) return;
        throw new IllegalArgumentException("Communities are started by Professionals, Experts and Organizations.");
    }

    private Community found(UUID communityId) {
        return communities.findById(communityId).filter(c -> !c.isRemoved())
                .orElseThrow(() -> new IllegalArgumentException("We couldn't find that community."));
    }

    private Community owned(UUID communityId, UUID actorId) {
        Community community = found(communityId);
        if (!community.getOwnerId().equals(actorId)) throw new IllegalArgumentException("Only the community's owner can do that.");
        return community;
    }

    /** The owner or an active moderator. */
    private Community managed(UUID communityId, UUID actorId) {
        Community community = found(communityId);
        if (!canManage(community, actorId)) throw new IllegalArgumentException("Only the owner or a moderator can do that.");
        return community;
    }

    private boolean canManage(Community community, UUID actorId) {
        return community.getOwnerId().equals(actorId) || members.findByCommunityIdAndUserId(community.getId(), actorId)
                .filter(m -> m.getStatus() == ACTIVE && m.isModerator()).isPresent();
    }

    private Community counted(Community c) {
        return c.withCounts(members.countByCommunityIdAndStatus(c.getId(), ACTIVE), posts.countByCommunityIdAndParentIdIsNullAndRemovedFalse(c.getId()));
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }

    private static String name(CommunityRequest request) {
        return request.actorName() == null || request.actorName().isBlank() ? "Gummi member" : request.actorName().trim();
    }
}

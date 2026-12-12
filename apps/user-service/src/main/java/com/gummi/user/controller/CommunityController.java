package com.gummi.user.controller;

import com.gummi.user.dto.CommunityRequest;
import com.gummi.user.dto.CommunityView;
import com.gummi.user.dto.ManageRequest;
import com.gummi.user.model.Community;
import com.gummi.user.service.CommunityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class CommunityController {

    private final CommunityService communities;

    public CommunityController(CommunityService communities) {
        this.communities = communities;
    }

    @GetMapping("/api/communities")
    public List<Community> list(@RequestParam(required = false) String career) {
        return communities.list(career);
    }

    /** Public for open communities; members-only posts need the viewer, so this POSTs too. */
    @GetMapping("/api/communities/{communityId}")
    public CommunityView publicView(@PathVariable UUID communityId) {
        return communities.view(communityId, null);
    }

    @PostMapping("/api/communities/{communityId}/view")
    public CommunityView view(@PathVariable UUID communityId, @Valid @RequestBody CommunityRequest request) {
        return communities.view(communityId, request.actorId());
    }

    @PostMapping("/api/communities/mine")
    public List<Community> mine(@Valid @RequestBody CommunityRequest request) {
        return communities.mine(request.actorId());
    }

    @PostMapping("/api/communities")
    public Community create(@Valid @RequestBody CommunityRequest request) {
        return communities.create(request);
    }

    @PostMapping("/api/communities/{communityId}/join")
    public CommunityView join(@PathVariable UUID communityId, @Valid @RequestBody CommunityRequest request) {
        return communities.join(communityId, request);
    }

    @PostMapping("/api/communities/{communityId}/leave")
    public CommunityView leave(@PathVariable UUID communityId, @Valid @RequestBody CommunityRequest request) {
        return communities.leave(communityId, request);
    }

    @PostMapping("/api/communities/{communityId}/requests/approve")
    public CommunityView approve(@PathVariable UUID communityId, @Valid @RequestBody CommunityRequest request) {
        return communities.decide(communityId, request, true);
    }

    @PostMapping("/api/communities/{communityId}/requests/decline")
    public CommunityView decline(@PathVariable UUID communityId, @Valid @RequestBody CommunityRequest request) {
        return communities.decide(communityId, request, false);
    }

    @PostMapping("/api/communities/{communityId}/posts")
    public CommunityView post(@PathVariable UUID communityId, @Valid @RequestBody CommunityRequest request) {
        return communities.post(communityId, request);
    }

    @PostMapping("/api/communities/{communityId}/posts/{postId}/remove")
    public CommunityView removePost(@PathVariable UUID communityId, @PathVariable UUID postId, @Valid @RequestBody CommunityRequest request) {
        return communities.removePost(communityId, postId, request.actorId());
    }

    // ---- Running a community: the owner, and moderators where noted ----

    @PostMapping("/api/communities/{communityId}/rules")
    public CommunityView rules(@PathVariable UUID communityId, @Valid @RequestBody ManageRequest request) {
        return communities.setRules(communityId, request);
    }

    @PostMapping("/api/communities/{communityId}/moderators/add")
    public CommunityView addModerator(@PathVariable UUID communityId, @Valid @RequestBody ManageRequest request) {
        return communities.setModerator(communityId, request, true);
    }

    @PostMapping("/api/communities/{communityId}/moderators/remove")
    public CommunityView removeModerator(@PathVariable UUID communityId, @Valid @RequestBody ManageRequest request) {
        return communities.setModerator(communityId, request, false);
    }

    @PostMapping("/api/communities/{communityId}/posts/{postId}/pin")
    public CommunityView pin(@PathVariable UUID communityId, @PathVariable UUID postId, @Valid @RequestBody ManageRequest request) {
        return communities.pin(communityId, postId, request.actorId(), true);
    }

    @PostMapping("/api/communities/{communityId}/posts/{postId}/unpin")
    public CommunityView unpin(@PathVariable UUID communityId, @PathVariable UUID postId, @Valid @RequestBody ManageRequest request) {
        return communities.pin(communityId, postId, request.actorId(), false);
    }

    @PostMapping("/api/communities/{communityId}/members/remove")
    public CommunityView removeMember(@PathVariable UUID communityId, @Valid @RequestBody ManageRequest request) {
        return communities.removeMember(communityId, request);
    }

    @PostMapping("/api/communities/{communityId}/members/unban")
    public CommunityView unban(@PathVariable UUID communityId, @Valid @RequestBody ManageRequest request) {
        return communities.unban(communityId, request);
    }

    /** Service to service: only the gateway's admin routes reach these. */
    @PostMapping("/internal/admin/community-posts/{postId}/remove")
    public Map<String, Object> adminRemovePost(@PathVariable UUID postId) {
        var post = communities.adminRemovePost(postId);
        return Map.of("success", true, "ownerId", post.getAuthorId().toString(), "title", "your post in a community");
    }

    @PostMapping("/internal/admin/communities/{communityId}/remove")
    public Map<String, Object> adminRemoveCommunity(@PathVariable UUID communityId) {
        var community = communities.adminRemoveCommunity(communityId);
        return Map.of("success", true, "ownerId", community.getOwnerId().toString(), "title", community.getName());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("success", false, "message", ex.getMessage()));
    }
}

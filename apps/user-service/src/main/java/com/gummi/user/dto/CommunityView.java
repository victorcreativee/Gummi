package com.gummi.user.dto;

import com.gummi.user.model.Community;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A community as one person sees it: whether they're in, and what's been said.
 * manage: the viewer is the owner or a moderator; requests, banned and insights are filled only then.
 */
public record CommunityView(
        Community community,
        String myStatus,
        boolean owner,
        boolean moderator,
        List<Post> posts,
        List<Person> requests,
        List<Person> members,
        List<Person> banned,
        Insights insights
) {
    public record Post(UUID id, UUID authorId, String authorName, String body, String link, Instant at, boolean mine,
                       boolean canRemove, boolean pinned, boolean canPin, List<Post> replies) {
    }

    public record Person(UUID userId, String name, Instant since, boolean moderator) {
    }

    /** Last 30 days, for whoever runs the community. */
    public record Insights(long newMembers, long posts, long activePosters, int waiting) {
    }
}

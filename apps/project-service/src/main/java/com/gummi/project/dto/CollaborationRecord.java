package com.gummi.project.dto;

/**
 * How someone works with a team, from what happened on Gummi projects rather than what they say.
 * Public: it uses counts only, never task titles or who said what.
 *
 * workedAgain: teammates who went on to finish another project with them.
 * onTimeRate: share of their finished tasks with a due date that were done by it; null until there are enough to mean something.
 * recentRating / earlierRating: average teammate rating on their latest two rated projects, and on the ones before; null until there are three.
 * strongest / weakest: rating dimensions that stand out; null when the ratings are even.
 */
public record CollaborationRecord(
        int completedProjects,
        int ledProjects,
        int activeProjects,
        int teammates,
        int workedAgain,
        int tasksDone,
        int datedTasks,
        Double onTimeRate,
        Double recentRating,
        Double earlierRating,
        String strongest,
        String weakest
) {
}

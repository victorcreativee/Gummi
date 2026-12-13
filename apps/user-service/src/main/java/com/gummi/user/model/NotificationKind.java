package com.gummi.user.model;

import java.util.List;

/**
 * The kinds of notification someone can switch off, worked out from where the notification links.
 * Anything that doesn't match (payments, account and safety notices) always arrives.
 */
public enum NotificationKind {
    MESSAGES("Messages", "When someone sends you a message", List.of("/messages")),
    WORK("Work and hiring", "Applications, offers, invitations and service requests", List.of("/opportunities", "/services", "/hiring", "/talent")),
    TEAMS("Teams and ventures", "Project invites, team tasks, teammate ratings and venture updates", List.of("/projects", "/ventures")),
    LEARNING("Learning", "Sessions, paths, mentoring and evaluator training", List.of("/learn", "/train")),
    COMMUNITIES("Communities", "Replies, join requests and moderator changes", List.of("/communities")),
    PROOFS("Proofs and standing", "Reviews of your work, challenges and Professional decisions", List.of("/proofs", "/challenges", "/professional", "/profile"));

    private final String label;
    private final String detail;
    private final List<String> prefixes;

    NotificationKind(String label, String detail, List<String> prefixes) {
        this.label = label;
        this.detail = detail;
        this.prefixes = prefixes;
    }

    public String label() { return label; }
    public String detail() { return detail; }

    /** null when the link isn't one that can be switched off. */
    public static NotificationKind of(String link) {
        if (link == null) return null;
        for (NotificationKind kind : values()) {
            for (String prefix : kind.prefixes) {
                if (link.equals(prefix) || link.startsWith(prefix + "/") || link.startsWith(prefix + "?") || link.startsWith(prefix + "#")
                        || (prefix.equals("/train") && link.startsWith("/training"))) {
                    return kind;
                }
            }
        }
        return null;
    }
}

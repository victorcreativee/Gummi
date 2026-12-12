package com.gummi.proof.service;

import com.gummi.proof.model.ProofSubmission;

import java.util.*;

/**
 * Flags a new proof that looks like someone else's: the same link, or nearly the same words.
 * It only flags for reviewers; it never blocks a submission.
 */
public final class DuplicateCheck {

    public static final String SAME_LINK = "SAME_LINK";
    public static final String SIMILAR_TEXT = "SIMILAR_TEXT";

    /** Word-trigram overlap above which two write-ups count as near copies. */
    static final double SIMILARITY_THRESHOLD = 0.6;
    /** Short write-ups share phrases by chance, so they aren't compared. */
    static final int MIN_WORDS = 20;

    public record Match(UUID proofId, String reason) {
    }

    private DuplicateCheck() {
    }

    /**
     * Only proofs posted before this one count: whoever posted first is the original, so editing
     * an older proof never flags it against a newer copy. Removed proofs and a pair an admin
     * already cleared are skipped.
     */
    public static Optional<Match> find(ProofSubmission proof, List<ProofSubmission> all) {
        String link = normalizeLink(proof.getProofLink());
        Set<String> shingles = shingles(textOf(proof));
        List<ProofSubmission> others = all.stream()
                .filter(o -> !o.getUserId().equals(proof.getUserId()))
                .filter(o -> !o.isRemoved())
                .filter(o -> o.getId() != null && !o.getId().equals(proof.getId()) && !o.getId().equals(proof.getDuplicateClearedOf()))
                .filter(o -> proof.getCreatedAt() == null || o.getCreatedAt() == null || o.getCreatedAt().isBefore(proof.getCreatedAt()))
                .toList();

        for (ProofSubmission other : others) {
            if (link != null && link.equals(normalizeLink(other.getProofLink()))) {
                return Optional.of(new Match(other.getId(), SAME_LINK));
            }
        }
        if (shingles.isEmpty()) return Optional.empty();
        for (ProofSubmission other : others) {
            if (similarity(shingles, shingles(textOf(other))) >= SIMILARITY_THRESHOLD) {
                return Optional.of(new Match(other.getId(), SIMILAR_TEXT));
            }
        }
        return Optional.empty();
    }

    /** "https://www.Figma.com/file/x/" -> "figma.com/file/x" */
    static String normalizeLink(String link) {
        if (link == null || link.isBlank()) return null;
        String value = link.trim().toLowerCase(Locale.ROOT)
                .replaceFirst("^https?://", "")
                .replaceFirst("^www\\.", "")
                .replaceAll("/+$", "");
        return value.isEmpty() ? null : value;
    }

    static double similarity(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> shared = new HashSet<>(a);
        shared.retainAll(b);
        Set<String> all = new HashSet<>(a);
        all.addAll(b);
        return (double) shared.size() / all.size();
    }

    static Set<String> shingles(String text) {
        String[] words = text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}\\s]", " ").trim().split("\\s+");
        if (words.length < MIN_WORDS) return Set.of();
        Set<String> result = new HashSet<>();
        for (int i = 0; i + 2 < words.length; i++) {
            result.add(words[i] + " " + words[i + 1] + " " + words[i + 2]);
        }
        return result;
    }

    private static String textOf(ProofSubmission proof) {
        return String.join(" ", Objects.toString(proof.getDescription(), ""),
                Objects.toString(proof.getProcess(), ""), Objects.toString(proof.getOutcome(), ""));
    }
}

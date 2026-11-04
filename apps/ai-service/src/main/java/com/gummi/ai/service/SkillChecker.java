package com.gummi.ai.service;

import com.gummi.ai.dto.SkillCheck;
import com.gummi.ai.dto.SkillCheck.ProofRef;
import com.gummi.ai.model.SkillLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Compares the skills someone claims with the work they've shared. Costs nothing and needs no AI.
 * A mention in a proof only reaches SHOWN: every level above that rests on people's reviews.
 */
final class SkillChecker {

    private static final Pattern NOT_A_WORD = Pattern.compile("[^\\p{L}\\p{N}+#]+");
    private static final List<String> SEARCHED = List.of("title", "description", "challenge", "process", "outcome", "toolsUsed");
    private static final int PROVEN_AT = 2;

    private SkillChecker() {
    }

    static List<SkillCheck> check(List<String> skills, List<Map<String, Object>> proofs) {
        return skills.stream().map(skill -> checkOne(skill, proofs)).toList();
    }

    private static SkillCheck checkOne(String skill, List<Map<String, Object>> proofs) {
        String needle = " " + words(skill) + " ";
        List<ProofRef> found = new ArrayList<>();
        int verified = 0;
        int reviews = 0;
        Integer bestScore = null;

        for (Map<String, Object> proof : proofs) {
            if (needle.isBlank() || !textOf(proof).contains(needle)) continue;

            boolean isVerified = "VERIFIED".equals(proof.get("reviewStatus"));
            int proofReviews = number(proof.get("reviewCount"));
            found.add(new ProofRef(String.valueOf(proof.get("id")), String.valueOf(proof.get("title")), isVerified));
            reviews += proofReviews;
            if (isVerified) verified++;
            if (proofReviews > 0) {
                int score = number(proof.get("verificationScore"));
                bestScore = bestScore == null ? score : Math.max(bestScore, score);
            }
        }

        SkillLevel level = verified >= PROVEN_AT ? SkillLevel.PROVEN
                : verified > 0 ? SkillLevel.VERIFIED
                : reviews > 0 ? SkillLevel.REVIEWED
                : found.isEmpty() ? SkillLevel.CLAIMED
                : SkillLevel.SHOWN;
        return new SkillCheck(skill, level, verified, reviews, bestScore, found, nextStep(level));
    }

    private static String nextStep(SkillLevel level) {
        return switch (level) {
            case CLAIMED -> "Share a proof that uses this skill, and name it in the write-up or tools.";
            case SHOWN -> "Get your proof reviewed by peers or an Expert.";
            case REVIEWED -> "A proof is verified by one Expert review, or three peer reviews, averaging 3.5 or more.";
            case VERIFIED -> "One more verified proof makes this skill proven.";
            case PROVEN -> null;
        };
    }

    private static String textOf(Map<String, Object> proof) {
        StringBuilder text = new StringBuilder(" ");
        for (String field : SEARCHED) {
            Object value = proof.get(field);
            if (value != null) text.append(words(value.toString())).append(' ');
        }
        return text.toString();
    }

    /** Lowercase words only, so "UI/UX Design" and "ui ux design" compare equal. */
    private static String words(String text) {
        return NOT_A_WORD.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ").trim();
    }

    private static int number(Object value) {
        return value instanceof Number n ? n.intValue() : 0;
    }
}

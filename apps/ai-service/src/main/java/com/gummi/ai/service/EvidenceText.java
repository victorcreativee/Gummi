package com.gummi.ai.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/** Lays someone's skills, proofs and reviews out as labelled plain text for the model. */
final class EvidenceText {

    private EvidenceText() {
    }

    static String of(List<String> skills, List<Map<String, Object>> proofs, Map<Object, List<Map<String, Object>>> reviews) {
        StringBuilder text = new StringBuilder("<skills>\n");
        skills.forEach(skill -> text.append("- ").append(skill).append('\n'));
        text.append("</skills>\n");

        for (Map<String, Object> proof : proofs) {
            text.append("\n<proof>\n").append(ProofText.of(proof, null)).append('\n');
            text.append("Status: ").append(proof.get("reviewStatus")).append('\n');
            for (Map<String, Object> review : reviews.getOrDefault(proof.get("id"), List.of())) {
                text.append("Review by a ").append(review.get("reviewerRole")).append(": ")
                        .append(review.get("strengths"));
                if (review.get("suggestions") != null) {
                    text.append(" Suggestion: ").append(review.get("suggestions"));
                }
                text.append('\n');
            }
            text.append("</proof>\n");
        }
        return text.toString();
    }

    static String fingerprint(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

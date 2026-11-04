package com.gummi.ai.service;

import com.gummi.ai.dto.SkillCheck;
import com.gummi.ai.model.SkillLevel;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SkillCheckerTest {

    private Map<String, Object> proof(String title, String tools, String status, int reviews, int score) {
        Map<String, Object> proof = new HashMap<>();
        proof.put("id", title);
        proof.put("title", title);
        proof.put("description", "A checkout flow for a Kigali shop.");
        proof.put("toolsUsed", tools);
        proof.put("reviewStatus", status);
        proof.put("reviewCount", reviews);
        proof.put("verificationScore", score);
        return proof;
    }

    private SkillCheck check(String skill, Map<String, Object>... proofs) {
        return SkillChecker.check(List.of(skill), List.of(proofs)).get(0);
    }

    @Test
    void aSkillWithNoWorkBehindItIsOnlyClaimed() {
        SkillCheck result = check("Python", proof("Dashboard", "Figma", "PENDING_REVIEW", 0, 0));
        assertEquals(SkillLevel.CLAIMED, result.level());
        assertTrue(result.proofs().isEmpty());
    }

    @Test
    void levelsRiseOnlyWithPeoplesReviews() {
        assertEquals(SkillLevel.SHOWN, check("Figma", proof("A", "Figma", "PENDING_REVIEW", 0, 0)).level());
        assertEquals(SkillLevel.REVIEWED, check("Figma", proof("A", "Figma", "IN_REVIEW", 2, 60)).level());
        assertEquals(SkillLevel.VERIFIED, check("Figma", proof("A", "Figma", "VERIFIED", 1, 87)).level());
        assertEquals(SkillLevel.PROVEN,
                check("Figma", proof("A", "Figma", "VERIFIED", 1, 87), proof("B", "Figma", "VERIFIED", 3, 74)).level());
    }

    @Test
    void wholeWordsAreMatchedAndPunctuationIgnored() {
        assertEquals(SkillLevel.CLAIMED, check("UI", proof("Build tool", "Node", "VERIFIED", 1, 80)).level());
        assertEquals(SkillLevel.VERIFIED, check("UI/UX Design", proof("A", "ui ux design", "VERIFIED", 1, 80)).level());
        assertEquals(SkillLevel.VERIFIED, check("C#", proof("A", "C#, SQL", "VERIFIED", 1, 80)).level());
    }

    @Test
    void theBestScoreAndEvidenceAreReported() {
        SkillCheck result = check("Figma", proof("A", "Figma", "VERIFIED", 1, 87), proof("B", "Figma", "IN_REVIEW", 2, 60));
        assertEquals(87, result.bestScore());
        assertEquals(1, result.verifiedProofs());
        assertEquals(3, result.reviews());
        assertEquals(2, result.proofs().size());
    }
}

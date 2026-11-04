package com.gummi.ai.dto;

import com.gummi.ai.model.SkillLevel;

import java.util.List;

/** One skill and the evidence behind it. */
public record SkillCheck(
        String skill,
        SkillLevel level,
        int verifiedProofs,
        int reviews,
        Integer bestScore,
        List<ProofRef> proofs,
        String nextStep
) {
    public record ProofRef(String id, String title, boolean verified) {
    }
}

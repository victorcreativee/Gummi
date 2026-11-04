package com.gummi.ai.dto;

import java.util.List;

/** The public skill check: built only from public skills, proofs and reviews. */
public record SkillReport(List<SkillCheck> skills) {
}

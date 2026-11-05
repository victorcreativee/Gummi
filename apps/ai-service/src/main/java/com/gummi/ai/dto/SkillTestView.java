package com.gummi.ai.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A sitting as the person sees it. The correct answers never leave the server. */
public record SkillTestView(Instant deadline, int passMark, List<Question> questions) {

    public record Question(UUID id, String prompt, List<String> options) {
    }
}

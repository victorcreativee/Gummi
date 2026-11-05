package com.gummi.ai.dto;

import com.gummi.ai.model.CareerCategory;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** An Expert's view of their career's training. Items carry no name or decision, so judgement stays independent. */
public record TrainingView(
        CareerCategory career,
        int labels,
        int professionalLabels,
        int notYetLabels,
        int labelsNeeded,
        int eachKindNeeded,
        boolean readyToTrain,
        Model model,
        String message,
        List<Item> items,
        List<Question> questions
) {
    public record Model(int version, int examples, double accuracy, Instant trainedAt) {
    }

    /** The correct answer comes first. Only Experts in the career ever see these. */
    public record Question(UUID id, String prompt, List<String> answers, boolean starter) {
    }

    public record Item(UUID evaluationId, List<Map<String, Object>> work) {
    }
}

package com.gummi.ai.service;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lays a proof (and the challenge it answers) out as labelled plain text for the model. */
final class ProofText {

    private ProofText() {
    }

    static String of(Map<String, Object> proof, Map<String, Object> challenge) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("Title", proof.get("title"));
        fields.put("Field", proof.get("careerCategory"));
        fields.put("Type", proof.get("proofType"));
        fields.put("Summary", proof.get("description"));
        fields.put("The problem", proof.get("challenge"));
        fields.put("Process", proof.get("process"));
        fields.put("Outcome", proof.get("outcome"));
        fields.put("Link to the work", proof.get("proofLink"));
        fields.put("Tools", proof.get("toolsUsed"));
        if (challenge != null) {
            fields.put("Answers the challenge", challenge.get("title"));
            fields.put("Challenge brief", challenge.get("brief"));
            fields.put("Challenge asks for", challenge.get("deliverables"));
        }

        StringBuilder text = new StringBuilder();
        fields.forEach((label, value) -> {
            if (value != null && !value.toString().isBlank()) {
                text.append(label).append(": ").append(value.toString().trim()).append("\n");
            }
        });
        return text.toString().trim();
    }
}

package com.gummi.ai.dto;

import com.gummi.ai.model.CareerCategory;

import java.util.List;

/** How close a Professional is to Expert, in each career they've passed. */
public record ExpertPath(List<Career> careers) {

    public record Career(CareerCategory career, boolean ready, List<Requirement> requirements) {
    }

    public record Requirement(String label, String have, boolean met) {
    }
}

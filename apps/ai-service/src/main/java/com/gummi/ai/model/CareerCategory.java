package com.gummi.ai.model;

/** The careers someone can become a Professional in. */
public enum CareerCategory {
    SOFTWARE_ENGINEERING("Software Engineering"),
    WEB_MOBILE_DEVELOPMENT("Web & Mobile Development"),
    CREATIVE_DESIGN("Creative & Visual Design"),
    GRAPHIC_DESIGN("Graphic Design"),
    FILM_MAKING("Film Making"),
    ANIMATION("Animation"),
    MOTION_DESIGN("Motion Design"),
    TECH_SCIENCE("Science & Technology Innovation");

    private final String label;

    CareerCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}

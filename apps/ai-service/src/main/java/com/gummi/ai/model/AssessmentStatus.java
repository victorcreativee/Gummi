package com.gummi.ai.model;

public enum AssessmentStatus {
    PENDING,
    READY,
    /** No API key is configured, so no first read was attempted. */
    UNAVAILABLE,
    FAILED
}

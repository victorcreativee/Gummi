package com.gummi.auth.model;

/**
 * The four roles from the GUMMI blueprint. Everyone belongs to one ecosystem;
 * the role only describes how they take part in it.
 */
public enum Role {
    MEMBER,
    EXPERT,
    ORGANIZATION,
    PARTNER;

    /** Expert status is earned through verified work, never chosen at signup. */
    public boolean isSelfAssignable() {
        return this != EXPERT;
    }
}

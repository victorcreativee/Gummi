package com.gummi.ai.model;

/** How far a skill is backed by evidence. Each step past SHOWN needs people to have reviewed the work. */
public enum SkillLevel {
    /** Listed on the profile, but no proof shows it. */
    CLAIMED,
    /** Appears in shared work that nobody has reviewed yet. */
    SHOWN,
    /** Appears in work that has reviews, but isn't verified. */
    REVIEWED,
    /** Appears in one verified proof. */
    VERIFIED,
    /** Appears in two or more verified proofs. */
    PROVEN
}

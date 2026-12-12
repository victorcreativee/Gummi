package com.gummi.learning.model;

/** What a path step asks for. Each is checked against real activity, never ticked by hand. */
public enum StepKind {
    /** Enter a specific challenge. Done when they've submitted proof to it. */
    CHALLENGE,
    /** Attend a kind of session in the path's career. Done when a session they had a seat in has ended. */
    SESSION,
    /** Build something and post it as proof. Done when they link one of their proofs. */
    PROOF,
    /** Pass Gummi's evaluator in the path's career. Done when they're a Professional in it. */
    PROFESSIONAL
}

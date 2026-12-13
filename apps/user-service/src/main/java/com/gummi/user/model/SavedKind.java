package com.gummi.user.model;

/** What can be saved, and where it lives in the web app. */
public enum SavedKind {
    OPPORTUNITY("/opportunities/"),
    CHALLENGE("/challenges/"),
    PROJECT("/projects/"),
    VENTURE("/ventures/"),
    SESSION("/learn/"),
    PROOF("/proofs/"),
    PERSON("/profile/");

    private final String path;

    SavedKind(String path) {
        this.path = path;
    }

    /** Built here from the id, never taken from the browser, so a saved link can't lead elsewhere. */
    public String linkTo(java.util.UUID id) {
        return path + id;
    }
}

package com.gummi.project.model;

public enum MemberStatus {
    REQUESTED,
    /** The lead asked them; they haven't answered. Not shown on the public team list. */
    INVITED,
    ACCEPTED,
    DECLINED
}

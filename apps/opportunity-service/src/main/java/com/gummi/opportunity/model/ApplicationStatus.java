package com.gummi.opportunity.model;

public enum ApplicationStatus {
    APPLIED,
    SHORTLISTED,
    OFFERED,
    /** The applicant took the offer. */
    ACCEPTED,
    /** The poster passed. */
    DECLINED,
    /** The applicant pulled out, or turned an offer down. */
    WITHDRAWN;

    public boolean isFinal() {
        return this == ACCEPTED || this == DECLINED || this == WITHDRAWN;
    }
}

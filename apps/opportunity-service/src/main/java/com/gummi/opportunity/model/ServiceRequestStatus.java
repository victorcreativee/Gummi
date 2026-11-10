package com.gummi.opportunity.model;

/** A request's way from asked to done. */
public enum ServiceRequestStatus {
    REQUESTED,
    ACCEPTED,
    DELIVERED,
    COMPLETED,
    DECLINED,
    CANCELLED;

    public boolean isOpen() {
        return this == REQUESTED || this == ACCEPTED || this == DELIVERED;
    }
}

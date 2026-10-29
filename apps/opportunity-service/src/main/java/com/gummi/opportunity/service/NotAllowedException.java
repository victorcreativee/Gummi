package com.gummi.opportunity.service;

/** The caller is known, but their role or the project's state doesn't permit this. */
public class NotAllowedException extends RuntimeException {

    public NotAllowedException(String message) {
        super(message);
    }
}

package com.gummi.proof.service;

/** The caller is known, but their role or history doesn't permit this. */
public class NotAllowedException extends RuntimeException {

    public NotAllowedException(String message) {
        super(message);
    }
}

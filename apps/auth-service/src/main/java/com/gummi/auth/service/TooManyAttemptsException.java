package com.gummi.auth.service;

/** Sign-in is paused for this account for a while after repeated wrong passwords. */
public class TooManyAttemptsException extends RuntimeException {

    public TooManyAttemptsException(long minutesLeft) {
        super("Too many wrong passwords. Try again in " + minutesLeft + (minutesLeft == 1 ? " minute" : " minutes")
                + ", or reset your password to get back in now.");
    }
}

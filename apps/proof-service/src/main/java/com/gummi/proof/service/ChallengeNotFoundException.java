package com.gummi.proof.service;

public class ChallengeNotFoundException extends RuntimeException {

    public ChallengeNotFoundException() {
        super("We couldn't find that challenge.");
    }
}

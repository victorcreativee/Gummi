package com.gummi.proof.service;

public class ProofNotFoundException extends RuntimeException {
    public ProofNotFoundException() {
        super("Proof not found");
    }
}

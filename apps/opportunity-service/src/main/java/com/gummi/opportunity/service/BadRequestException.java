package com.gummi.opportunity.service;

/** The request is understood but its details can't be accepted. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}

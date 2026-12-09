package com.emob.chargers.domain.exception;

/** The operation clashes with the current state of the resource (duplicate, invalid status). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}

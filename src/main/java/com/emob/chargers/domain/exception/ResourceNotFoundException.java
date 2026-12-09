package com.emob.chargers.domain.exception;

/** The requested resource does not exist (or was decommissioned). */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super("%s with id '%s' not found".formatted(resource, id));
    }
}

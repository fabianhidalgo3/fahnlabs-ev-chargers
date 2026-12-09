package com.emob.chargers.domain.exception;

/** The submitted data violates a business rule (treated as an invalid request). */
public class BusinessRuleException extends RuntimeException {

    private final String field;

    public BusinessRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}

package com.acme.supportdesk.common;

/**
 * Thrown when a request is well-formed but breaks a business rule
 * (e.g. reopening a closed ticket, assigning to an inactive agent). Mapped to HTTP 409.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}

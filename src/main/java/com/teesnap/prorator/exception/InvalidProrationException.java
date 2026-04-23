package com.teesnap.prorator.exception;
/**
 * Thrown when a proration request violates a business rule.
 *
 * @author Teesnap Development
 * @version 2.0.0
 */
public class InvalidProrationException extends RuntimeException {
    public InvalidProrationException(String message) {
        super(message);
    }
}

package com.teesnap.prorator.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Standardised error response body returned by all API error handlers.
 *
 * @param timestamp  ISO-8601 instant when the error occurred
 * @param status     HTTP status code
 * @param error      short error category label
 * @param message    human-readable summary (single error)
 * @param fieldErrors per-field validation messages (nullable)
 *
 * @author Teesnap Development
 * @version 2.0.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        List<String> fieldErrors
) {

    /**
     * Factory for single-message errors (business-rule violations, generic errors).
     *
     * @param status  HTTP status code
     * @param error   error category
     * @param message description
     * @return a new {@code ErrorResponse}
     */
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(Instant.now(), status, error, message, null);
    }

    /**
     * Factory for validation errors with per-field details.
     *
     * @param status      HTTP status code
     * @param error       error category
     * @param message     summary
     * @param fieldErrors individual field-level messages
     * @return a new {@code ErrorResponse}
     */
    public static ErrorResponse ofValidation(int status, String error, String message,
                                             List<String> fieldErrors) {
        return new ErrorResponse(Instant.now(), status, error, message, fieldErrors);
    }
}


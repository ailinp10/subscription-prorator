package com.teesnap.prorator.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Centralised exception handler that translates exceptions into
 * consistent {@link ErrorResponse} JSON payloads.
 *
 * <p>Handles three categories of errors:</p>
 * <ol>
 *   <li><b>Validation errors</b> — field-level constraint violations.</li>
 *   <li><b>Business-rule violations</b> — custom domain exceptions.</li>
 *   <li><b>Unexpected errors</b> — catch-all for unhandled exceptions.</li>
 * </ol>
 *
 * @author Teesnap Development
 * @version 2.0.0
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles Jakarta Bean Validation constraint violations.
     *
     * @param ex the validation exception
     * @return 400 Bad Request with per-field error details
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        List<String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .sorted()
                .toList();

        log.warn("Validation failed: {}", fieldErrors);

        ErrorResponse body = ErrorResponse.ofValidation(
                HttpStatus.BAD_REQUEST.value(),
                "Validation Failed",
                "One or more fields have invalid values",
                fieldErrors);

        return ResponseEntity.badRequest().body(body);
    }

    /**
     * Handles domain-specific proration rule violations.
     *
     * @param ex the business-rule exception
     * @return 422 Unprocessable Entity with the violation message
     */
    @ExceptionHandler(InvalidProrationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidProration(InvalidProrationException ex) {
        log.warn("Business rule violation: {}", ex.getMessage());

        ErrorResponse body = ErrorResponse.of(
                HttpStatus.UNPROCESSABLE_ENTITY.value(),
                "Business Rule Violation",
                ex.getMessage());

        return ResponseEntity.unprocessableEntity().body(body);
    }

    /**
     * Handles any {@link IllegalArgumentException} not covered above.
     *
     * @param ex the exception
     * @return 400 Bad Request
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Illegal argument: {}", ex.getMessage());

        ErrorResponse body = ErrorResponse.of(
                HttpStatus.BAD_REQUEST.value(),
                "Invalid Request",
                ex.getMessage());

        return ResponseEntity.badRequest().body(body);
    }

    /**
     * Catch-all for unexpected server errors.
     *
     * @param ex the exception
     * @return 500 Internal Server Error (message intentionally vague)
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);

        ErrorResponse body = ErrorResponse.of(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                "An unexpected error occurred. Please try again later.");

        return ResponseEntity.internalServerError().body(body);
    }
}

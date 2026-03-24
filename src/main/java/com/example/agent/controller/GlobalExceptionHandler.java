package com.example.agent.controller;

import com.example.agent.model.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║                   GLOBAL EXCEPTION HANDLER                          ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 *
 * Centralises exception-to-HTTP response mapping for the entire application.
 *
 * {@code @RestControllerAdvice} makes this class an interceptor that wraps
 * all {@code @RestController} classes. When any controller throws an exception,
 * Spring MVC looks for an {@code @ExceptionHandler} here that matches the
 * exception type.
 *
 * Benefits over try/catch in every controller:
 *   - Single place to maintain error response format
 *   - Controllers stay clean (no boilerplate error handling)
 *   - Consistent JSON error structure across all endpoints
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles Bean Validation failures from {@code @Valid} annotated parameters.
     *
     * Triggered when a request body fails validation (e.g., blank message,
     * message too long). Returns HTTP 400 Bad Request with field-level details.
     *
     * @param ex the validation exception containing all constraint violations
     * @return HTTP 400 with a summary of validation failures
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        // Collect all field errors into a single readable message
        // e.g., "message: must not be blank; message: size must be between 1 and 4000"
        String details = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("Validation failed: {}", details);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Bad Request", "Validation failed: " + details));
    }

    /**
     * Handles all RuntimeExceptions thrown by the service layer.
     *
     * Catches generic errors including:
     *   - LLM API failures (OpenAI errors, rate limits, etc.)
     *   - Unexpected tool execution errors
     *
     * @param ex the runtime exception
     * @return HTTP 500 with a sanitised error message
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleRuntimeException(RuntimeException ex) {
        // Log the full stack trace for server-side debugging
        log.error("Runtime error: {}", ex.getMessage(), ex);

        // Return a sanitised message to the client (don't expose stack traces)
        String clientMessage = ex.getMessage() != null
                ? ex.getMessage()
                : "An unexpected error occurred. Please try again.";

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "Internal Server Error", clientMessage));
    }

    /**
     * Catch-all handler for any other uncaught exceptions.
     *
     * This is the safety net — should rarely be triggered if specific
     * handlers above cover the common cases.
     *
     * @param ex any unhandled exception
     * @return HTTP 500
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "Internal Server Error",
                        "An unexpected error occurred. Please try again later."));
    }
}

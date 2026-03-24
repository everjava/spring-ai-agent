package com.example.agent.model;

import java.time.LocalDateTime;

/**
 * Standard error response returned by the REST API for 4xx/5xx responses.
 *
 * Having a consistent error schema means API clients can always parse
 * the body in a uniform way regardless of the error type.
 *
 * @param status    HTTP status code (e.g., 400, 500)
 * @param error     short error label (e.g., "Bad Request", "Internal Server Error")
 * @param message   human-readable description of what went wrong
 * @param timestamp when the error occurred
 */
public record ErrorResponse(
        int status,
        String error,
        String message,
        LocalDateTime timestamp
) {
    /**
     * Factory method for creating error responses.
     *
     * @param status  HTTP status code
     * @param error   short error category
     * @param message detailed description
     * @return a populated ErrorResponse
     */
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, LocalDateTime.now());
    }
}

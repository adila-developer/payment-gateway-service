package com.adila.paymentgateway.presentation.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * Standard error response DTO.
 * Provides consistent error format across all API endpoints.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /**
     * Timestamp when the error occurred.
     */
    private Instant timestamp;

    /**
     * HTTP status code.
     */
    private int status;

    /**
     * Machine-readable error code (e.g., "PG-1001").
     * Clients can use this for programmatic error handling.
     */
    private String code;

    /**
     * Human-readable error category (e.g., "Not Found", "Bad Request").
     */
    private String error;

    /**
     * Detailed error message.
     */
    private String message;

    /**
     * Request path that caused the error.
     */
    private String path;

    /**
     * Whether the client can retry this request.
     */
    private Boolean retryable;

    /**
     * Field-level validation errors.
     */
    private List<FieldError> fieldErrors;

    /**
     * Trace ID for debugging (if available).
     */
    private String traceId;

    /**
     * Correlation ID for distributed tracing.
     */
    private String correlationId;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldError {
        private String field;
        private String message;
        private Object rejectedValue;
    }

    /**
     * Create a simple error response without error code (legacy support).
     */
    public static ErrorResponse of(int status, String error, String message, String path) {
        return ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status)
                .error(error)
                .message(message)
                .path(path)
                .build();
    }

    /**
     * Create an error response with error code.
     */
    public static ErrorResponse of(String code, int status, String error, String message, String path) {
        return ErrorResponse.builder()
                .timestamp(Instant.now())
                .code(code)
                .status(status)
                .error(error)
                .message(message)
                .path(path)
                .build();
    }

    /**
     * Create an error response with error code and retryable flag.
     */
    public static ErrorResponse of(String code, int status, String error, String message, String path, boolean retryable) {
        return ErrorResponse.builder()
                .timestamp(Instant.now())
                .code(code)
                .status(status)
                .error(error)
                .message(message)
                .path(path)
                .retryable(retryable)
                .build();
    }

    /**
     * Create a validation error response.
     */
    public static ErrorResponse validation(String path, List<FieldError> fieldErrors) {
        return ErrorResponse.builder()
                .timestamp(Instant.now())
                .code("PG-5001")
                .status(400)
                .error("Validation Failed")
                .message("Request validation failed")
                .path(path)
                .retryable(false)
                .fieldErrors(fieldErrors)
                .build();
    }

    /**
     * Create an internal server error response.
     */
    public static ErrorResponse internalError(String path, String traceId) {
        return ErrorResponse.builder()
                .timestamp(Instant.now())
                .code("PG-9001")
                .status(500)
                .error("Internal Server Error")
                .message("An unexpected error occurred. Please try again later.")
                .path(path)
                .retryable(true)
                .traceId(traceId)
                .build();
    }
}

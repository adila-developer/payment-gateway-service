package com.adila.paymentgateway.presentation.exception;

import com.adila.paymentgateway.application.exception.*;
import com.adila.paymentgateway.infrastructure.web.CorrelationIdFilter;
import com.adila.paymentgateway.presentation.dtos.ErrorResponse;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Global exception handler for REST controllers.
 * Provides consistent error responses with proper error codes and metrics.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private final MeterRegistry meterRegistry;

    public GlobalExceptionHandler(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    // ==================== Payment Gateway Exceptions ====================

    /**
     * Handle all PaymentGatewayException subclasses.
     * This is the primary handler for all domain-specific exceptions.
     */
    @ExceptionHandler(PaymentGatewayException.class)
    public ResponseEntity<ErrorResponse> handlePaymentGatewayException(
            PaymentGatewayException ex,
            HttpServletRequest request) {

        ErrorCode errorCode = ex.getErrorCode();
        HttpStatus status = errorCode.getHttpStatus();

        // Log based on severity
        if (ex.isServerError()) {
            log.error("[{}] {}: {}", errorCode.getCode(), errorCode.getDefaultMessage(),
                    ex.getDetails(), ex);
        } else {
            log.warn("[{}] {}: {}", errorCode.getCode(), errorCode.getDefaultMessage(),
                    ex.getDetails());
        }

        // Record metric
        recordErrorMetric(errorCode.getCode(), status.value());

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code(errorCode.getCode())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .retryable(ex.isRetryable())
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(status).body(response);
    }

    // ==================== Validation Exceptions ====================

    /**
     * Handle validation errors from @Valid annotations on request bodies.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::mapFieldError)
                .collect(Collectors.toList());

        log.warn("[PG-5001] Validation failed: {} errors on {}",
                fieldErrors.size(), request.getRequestURI());

        recordErrorMetric("PG-5001", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5001")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Validation Failed")
                .message("Request validation failed")
                .path(request.getRequestURI())
                .retryable(false)
                .fieldErrors(fieldErrors)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handle constraint violations from @Validated on path/query parameters.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {

        Set<ConstraintViolation<?>> violations = ex.getConstraintViolations();

        List<ErrorResponse.FieldError> fieldErrors = violations.stream()
                .map(violation -> ErrorResponse.FieldError.builder()
                        .field(extractFieldName(violation))
                        .message(violation.getMessage())
                        .rejectedValue(violation.getInvalidValue())
                        .build())
                .collect(Collectors.toList());

        log.warn("[PG-5001] Constraint violation: {} errors on {}",
                fieldErrors.size(), request.getRequestURI());

        recordErrorMetric("PG-5001", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5001")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Validation Failed")
                .message("Request validation failed")
                .path(request.getRequestURI())
                .retryable(false)
                .fieldErrors(fieldErrors)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handle type mismatch errors (e.g., invalid UUID format).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        String message = String.format("Invalid value '%s' for parameter '%s'",
                ex.getValue(), ex.getName());

        log.warn("[PG-5001] Type mismatch: {}", message);
        recordErrorMetric("PG-5001", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5001")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(message)
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handle malformed JSON or unreadable request body.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        String message = "Malformed JSON request or invalid request body";

        // Extract more specific message if available
        Throwable cause = ex.getCause();
        if (cause != null && cause.getMessage() != null) {
            // Sanitize the message to avoid exposing internal details
            String causeMessage = cause.getMessage();
            if (causeMessage.contains("Unrecognized field")) {
                message = causeMessage.substring(0, Math.min(causeMessage.indexOf('\n'), causeMessage.length()));
            } else if (causeMessage.contains("Cannot deserialize")) {
                message = "Invalid JSON format: unable to parse request body";
            }
        }

        log.warn("[PG-5001] Message not readable: {}", ex.getMessage());
        recordErrorMetric("PG-5001", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5001")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(message)
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handle missing required request headers.
     */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingHeader(
            MissingRequestHeaderException ex,
            HttpServletRequest request) {

        String message = String.format("Required header '%s' is missing", ex.getHeaderName());

        log.warn("[PG-5001] Missing header: {}", ex.getHeaderName());
        recordErrorMetric("PG-5001", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5001")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(message)
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handle missing required request parameters.
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request) {

        String message = String.format("Required parameter '%s' of type %s is missing",
                ex.getParameterName(), ex.getParameterType());

        log.warn("[PG-5001] Missing parameter: {}", ex.getParameterName());
        recordErrorMetric("PG-5001", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5001")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(message)
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handle illegal argument exceptions (typically from value object validation).
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {

        log.warn("[PG-5001] Invalid argument: {}", ex.getMessage());
        recordErrorMetric("PG-5001", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5001")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    // ==================== Security Exceptions ====================

    /**
     * Handle access denied exceptions from Spring Security.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request) {

        log.warn("[PG-9004] Access denied: {} on {}", ex.getMessage(), request.getRequestURI());
        recordErrorMetric("PG-9004", 403);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-9004")
                .status(HttpStatus.FORBIDDEN.value())
                .error("Forbidden")
                .message("Access denied")
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    // ==================== State Exceptions ====================

    /**
     * Handle illegal state exceptions (business rule violations).
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(
            IllegalStateException ex,
            HttpServletRequest request) {

        log.warn("[PG-1003] Invalid state: {}", ex.getMessage());
        recordErrorMetric("PG-1003", 409);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-1003")
                .status(HttpStatus.CONFLICT.value())
                .error("Conflict")
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Handle unsupported operation exceptions.
     */
    @ExceptionHandler(UnsupportedOperationException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedOperation(
            UnsupportedOperationException ex,
            HttpServletRequest request) {

        log.warn("[PG-5004] Unsupported operation: {}", ex.getMessage());
        recordErrorMetric("PG-5004", 400);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-5004")
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Bad Request")
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    // ==================== Resource Exceptions ====================

    /**
     * Handle requests to non-existent endpoints.
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoHandlerFound(
            NoHandlerFoundException ex,
            HttpServletRequest request) {

        String message = String.format("No endpoint found for %s %s",
                ex.getHttpMethod(), ex.getRequestURL());

        log.warn("[PG-9005] No handler found: {} {}", ex.getHttpMethod(), ex.getRequestURL());
        recordErrorMetric("PG-9005", 404);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-9005")
                .status(HttpStatus.NOT_FOUND.value())
                .error("Not Found")
                .message(message)
                .path(request.getRequestURI())
                .retryable(false)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    // ==================== Generic Exception Handler ====================

    /**
     * Catch-all handler for unexpected exceptions.
     * Generates a trace ID for debugging and hides internal details.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        // Use correlation ID as trace ID, or generate new one
        String traceId = getCorrelationId();
        if (traceId == null || traceId.length() > 8) {
            traceId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }

        log.error("[PG-9001] Unexpected error (traceId={}): {} on {}",
                traceId, ex.getMessage(), request.getRequestURI(), ex);

        recordErrorMetric("PG-9001", 500);

        ErrorResponse response = ErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .code("PG-9001")
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Internal Server Error")
                .message("An unexpected error occurred. Please try again later.")
                .path(request.getRequestURI())
                .retryable(true)
                .traceId(traceId)
                .correlationId(getCorrelationId())
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    // ==================== Helper Methods ====================

    private ErrorResponse.FieldError mapFieldError(FieldError fieldError) {
        return ErrorResponse.FieldError.builder()
                .field(fieldError.getField())
                .message(fieldError.getDefaultMessage())
                .rejectedValue(fieldError.getRejectedValue())
                .build();
    }

    private String extractFieldName(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        // Extract just the field name from paths like "methodName.paramName"
        int lastDot = path.lastIndexOf('.');
        return lastDot >= 0 ? path.substring(lastDot + 1) : path;
    }

    private String getCorrelationId() {
        return MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID);
    }

    private void recordErrorMetric(String errorCode, int httpStatus) {
        Counter.builder("payment.gateway.errors")
                .tag("error_code", errorCode)
                .tag("http_status", String.valueOf(httpStatus))
                .description("Payment gateway error count by error code")
                .register(meterRegistry)
                .increment();
    }
}

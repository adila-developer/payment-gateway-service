package com.adila.paymentgateway.infrastructure.common;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A functional result type for integration calls that can either succeed or fail.
 * <p>
 * This pattern provides an alternative to exception-based error handling,
 * allowing callers to handle success and failure cases explicitly without
 * try-catch blocks.
 * <p>
 * Usage:
 * <pre>
 * IntegrationResult<Order> result = payPalClient.createOrder(request);
 * result.onSuccess(order -> process(order))
 *       .onFailure(reason -> handleFailure(reason));
 * </pre>
 *
 * @param <T> the type of value on success
 */
public sealed interface IntegrationResult<T> permits IntegrationResult.Success, IntegrationResult.Failure {

    /**
     * Represents the reason for integration failure.
     */
    enum FailureReason {
        /**
         * Circuit breaker is open - service is considered unavailable.
         */
        CIRCUIT_BREAKER_OPEN(true, "Service circuit breaker is open"),

        /**
         * Request timed out.
         */
        TIMEOUT(true, "Request timed out"),

        /**
         * Network connectivity issue.
         */
        NETWORK_ERROR(true, "Network error occurred"),

        /**
         * Validation error from provider.
         */
        VALIDATION_ERROR(false, "Validation error"),

        /**
         * Provider returned an error response.
         */
        SERVICE_ERROR(false, "Service error"),

        /**
         * Provider returned invalid/empty response.
         */
        INVALID_RESPONSE(false, "Invalid response from provider"),

        /**
         * Authentication/authorization failure.
         */
        AUTH_ERROR(false, "Authentication error"),

        /**
         * Rate limit exceeded.
         */
        RATE_LIMITED(true, "Rate limit exceeded");

        private final boolean retryable;
        private final String defaultMessage;

        FailureReason(boolean retryable, String defaultMessage) {
            this.retryable = retryable;
            this.defaultMessage = defaultMessage;
        }

        public boolean isRetryable() {
            return retryable;
        }

        public String getDefaultMessage() {
            return defaultMessage;
        }
    }

    boolean isSuccess();

    default boolean isFailure() {
        return !isSuccess();
    }

    Optional<T> getValue();

    Optional<FailureReason> getFailureReason();

    Optional<String> getErrorMessage();

    Optional<Throwable> getCause();

    /**
     * Gets the value or throws an exception if this is a failure.
     *
     * @return the value
     * @throws IntegrationException if this is a failure
     */
    T getOrThrow();

    /**
     * Maps the success value to a new type.
     *
     * @param mapper the mapping function
     * @param <U>    the new type
     * @return a new result with the mapped value
     */
    <U> IntegrationResult<U> map(Function<T, U> mapper);

    /**
     * Executes the given consumer if this is a success.
     *
     * @param consumer the consumer to execute
     * @return this result for chaining
     */
    IntegrationResult<T> onSuccess(Consumer<T> consumer);

    /**
     * Executes the given consumer if this is a failure.
     *
     * @param consumer the consumer to execute
     * @return this result for chaining
     */
    IntegrationResult<T> onFailure(Consumer<FailureReason> consumer);

    // Factory methods
    static <T> IntegrationResult<T> success(T value) {
        return new Success<>(value);
    }

    static <T> IntegrationResult<T> failure(FailureReason reason, String message) {
        return new Failure<>(reason, message, null);
    }

    static <T> IntegrationResult<T> failure(FailureReason reason, String message, Throwable cause) {
        return new Failure<>(reason, message, cause);
    }

    static <T> IntegrationResult<T> timeout(String message) {
        return new Failure<>(FailureReason.TIMEOUT, message, null);
    }

    static <T> IntegrationResult<T> circuitBreakerOpen(String message) {
        return new Failure<>(FailureReason.CIRCUIT_BREAKER_OPEN, message, null);
    }

    static <T> IntegrationResult<T> networkError(String message, Throwable cause) {
        return new Failure<>(FailureReason.NETWORK_ERROR, message, cause);
    }

    static <T> IntegrationResult<T> serviceError(String message, Throwable cause) {
        return new Failure<>(FailureReason.SERVICE_ERROR, message, cause);
    }

    static <T> IntegrationResult<T> validationError(String message) {
        return new Failure<>(FailureReason.VALIDATION_ERROR, message, null);
    }

    static <T> IntegrationResult<T> invalidResponse(String message) {
        return new Failure<>(FailureReason.INVALID_RESPONSE, message, null);
    }

    /**
     * Creates a failure result from a throwable, auto-detecting the failure reason.
     *
     * @param throwable the exception
     * @param <T>       the value type
     * @return a failure result with appropriate reason
     */
    static <T> IntegrationResult<T> fromThrowable(Throwable throwable) {
        FailureReason reason = detectFailureReason(throwable);
        return new Failure<>(reason, throwable.getMessage(), throwable);
    }

    private static FailureReason detectFailureReason(Throwable throwable) {
        if (throwable == null) {
            return FailureReason.SERVICE_ERROR;
        }

        String className = throwable.getClass().getName();
        String message = throwable.getMessage() != null ? throwable.getMessage().toLowerCase() : "";

        // Check for circuit breaker exceptions
        if (className.contains("CircuitBreaker") || className.contains("CallNotPermitted")) {
            return FailureReason.CIRCUIT_BREAKER_OPEN;
        }

        // Check for timeout exceptions
        if (className.contains("Timeout") || message.contains("timeout") || message.contains("timed out")) {
            return FailureReason.TIMEOUT;
        }

        // Check for network errors
        if (className.contains("ResourceAccess") || className.contains("Connect") ||
            message.contains("connection") || message.contains("network")) {
            return FailureReason.NETWORK_ERROR;
        }

        // Check for rate limiting
        if (message.contains("rate limit") || message.contains("too many requests")) {
            return FailureReason.RATE_LIMITED;
        }

        // Check for auth errors
        if (message.contains("unauthorized") || message.contains("forbidden") || message.contains("401") || message.contains("403")) {
            return FailureReason.AUTH_ERROR;
        }

        return FailureReason.SERVICE_ERROR;
    }

    // Implementation classes
    record Success<T>(T value) implements IntegrationResult<T> {
        @Override
        public boolean isSuccess() {
            return true;
        }

        @Override
        public Optional<T> getValue() {
            return Optional.ofNullable(value);
        }

        @Override
        public Optional<FailureReason> getFailureReason() {
            return Optional.empty();
        }

        @Override
        public Optional<String> getErrorMessage() {
            return Optional.empty();
        }

        @Override
        public Optional<Throwable> getCause() {
            return Optional.empty();
        }

        @Override
        public T getOrThrow() {
            return value;
        }

        @Override
        public <U> IntegrationResult<U> map(Function<T, U> mapper) {
            return new Success<>(mapper.apply(value));
        }

        @Override
        public IntegrationResult<T> onSuccess(Consumer<T> consumer) {
            consumer.accept(value);
            return this;
        }

        @Override
        public IntegrationResult<T> onFailure(Consumer<FailureReason> consumer) {
            return this;
        }
    }

    record Failure<T>(FailureReason reason, String message, Throwable cause) implements IntegrationResult<T> {
        @Override
        public boolean isSuccess() {
            return false;
        }

        @Override
        public Optional<T> getValue() {
            return Optional.empty();
        }

        @Override
        public Optional<FailureReason> getFailureReason() {
            return Optional.of(reason);
        }

        @Override
        public Optional<String> getErrorMessage() {
            return Optional.ofNullable(message);
        }

        @Override
        public Optional<Throwable> getCause() {
            return Optional.ofNullable(cause);
        }

        @Override
        public T getOrThrow() {
            throw new IntegrationException(reason, message, cause);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <U> IntegrationResult<U> map(Function<T, U> mapper) {
            return (IntegrationResult<U>) this;
        }

        @Override
        public IntegrationResult<T> onSuccess(Consumer<T> consumer) {
            return this;
        }

        @Override
        public IntegrationResult<T> onFailure(Consumer<FailureReason> consumer) {
            consumer.accept(reason);
            return this;
        }
    }
}

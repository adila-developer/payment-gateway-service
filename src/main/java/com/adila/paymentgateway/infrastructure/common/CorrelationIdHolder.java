package com.adila.paymentgateway.infrastructure.common;

import java.util.UUID;

/**
 * Thread-local holder for correlation IDs used in distributed tracing.
 * <p>
 * Correlation IDs are used to trace requests across multiple services.
 * They should be set at the entry point (e.g., HTTP filter, message listener)
 * and cleared after the request is processed.
 * <p>
 * Usage:
 * <pre>
 * // At entry point (filter, interceptor)
 * CorrelationIdHolder.set(requestCorrelationId);
 * try {
 *     // Process request
 * } finally {
 *     CorrelationIdHolder.clear();
 * }
 *
 * // In services
 * String correlationId = CorrelationIdHolder.getOrGenerate();
 * log.info("[{}] Processing request", correlationId);
 * </pre>
 */
public final class CorrelationIdHolder {

    private static final ThreadLocal<String> CORRELATION_ID = new ThreadLocal<>();

    public static final String HEADER_NAME = "X-Correlation-ID";
    public static final String MDC_KEY = "correlationId";

    private CorrelationIdHolder() {
        // Utility class
    }

    /**
     * Sets the correlation ID for the current thread.
     *
     * @param correlationId the correlation ID
     */
    public static void set(String correlationId) {
        CORRELATION_ID.set(correlationId);
    }

    /**
     * Gets the correlation ID for the current thread.
     *
     * @return the correlation ID, or null if not set
     */
    public static String get() {
        return CORRELATION_ID.get();
    }

    /**
     * Gets the correlation ID for the current thread, or generates a new one if not set.
     *
     * @return the correlation ID
     */
    public static String getOrGenerate() {
        String id = CORRELATION_ID.get();
        if (id == null) {
            id = generate();
            CORRELATION_ID.set(id);
        }
        return id;
    }

    /**
     * Clears the correlation ID for the current thread.
     */
    public static void clear() {
        CORRELATION_ID.remove();
    }

    /**
     * Generates a new correlation ID.
     *
     * @return a new correlation ID
     */
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}

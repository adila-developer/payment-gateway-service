package com.adila.paymentgateway.infrastructure.web;

import org.slf4j.MDC;

import java.util.Optional;

/**
 * Utility class for accessing request context information.
 * Provides static methods to retrieve correlation ID and other request metadata.
 */
public final class RequestContextHolder {

    private RequestContextHolder() {
        // Utility class
    }

    /**
     * Get the current correlation ID from MDC.
     *
     * @return Optional containing the correlation ID, or empty if not available
     */
    public static Optional<String> getCorrelationId() {
        return Optional.ofNullable(MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID));
    }

    /**
     * Get the current correlation ID, or generate a new one if not available.
     *
     * @return The correlation ID
     */
    public static String getCorrelationIdOrGenerate() {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID);
        if (correlationId == null) {
            correlationId = java.util.UUID.randomUUID().toString();
            MDC.put(CorrelationIdFilter.MDC_CORRELATION_ID, correlationId);
        }
        return correlationId;
    }

    /**
     * Get the current request path from MDC.
     *
     * @return Optional containing the request path, or empty if not available
     */
    public static Optional<String> getRequestPath() {
        return Optional.ofNullable(MDC.get(CorrelationIdFilter.MDC_REQUEST_PATH));
    }

    /**
     * Get the current request method from MDC.
     *
     * @return Optional containing the request method, or empty if not available
     */
    public static Optional<String> getRequestMethod() {
        return Optional.ofNullable(MDC.get(CorrelationIdFilter.MDC_REQUEST_METHOD));
    }
}

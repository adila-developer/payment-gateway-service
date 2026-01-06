package com.adila.paymentgateway.infrastructure.config;

import com.adila.paymentgateway.infrastructure.common.CorrelationIdHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filter that extracts or generates correlation IDs for request tracing.
 * <p>
 * If the incoming request has an X-Correlation-ID header, it is used.
 * Otherwise, a new correlation ID is generated.
 * The correlation ID is added to the response headers and MDC for logging.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String correlationId = request.getHeader(CorrelationIdHolder.HEADER_NAME);

        if (correlationId == null || correlationId.isBlank()) {
            correlationId = CorrelationIdHolder.generate();
        }

        CorrelationIdHolder.set(correlationId);
        MDC.put(CorrelationIdHolder.MDC_KEY, correlationId);

        response.setHeader(CorrelationIdHolder.HEADER_NAME, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            CorrelationIdHolder.clear();
            MDC.remove(CorrelationIdHolder.MDC_KEY);
        }
    }
}

package com.adila.paymentgateway.infrastructure.audit;

import com.adila.paymentgateway.application.ports.AuditLogger;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.UUID;

/**
 * Infrastructure adapter that implements AuditLogger.
 * <p>
 * Writes audit logs to the database with request context enrichment.
 * Uses REQUIRES_NEW propagation to ensure audit logs are written even if the
 * main transaction rolls back.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuditLoggerAdapter implements AuditLogger {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logCreate(String entityType, UUID entityId, Object entity, UUID userId) {
        try {
            AuditLogEntity auditLog = AuditLogEntity.builder()
                    .entityType(entityType)
                    .entityId(entityId != null ? entityId.toString() : null)
                    .action(AuditAction.CREATE)
                    .newState(serializeToJson(entity))
                    .userId(userId)
                    .success(true)
                    .timestamp(Instant.now())
                    .build();

            enrichWithRequestContext(auditLog);
            auditLogRepository.save(auditLog);

            log.debug("Audit: {} created - {}", entityType, entityId);
        } catch (Exception e) {
            log.error("Failed to create audit log for {} creation: {}", entityType, entityId, e);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logStatusChange(String entityType, UUID entityId, String oldStatus,
                                String newStatus, String reason, UUID userId) {
        try {
            AuditLogEntity auditLog = AuditLogEntity.builder()
                    .entityType(entityType)
                    .entityId(entityId != null ? entityId.toString() : null)
                    .action(AuditAction.STATUS_CHANGE)
                    .oldStatus(oldStatus)
                    .newStatus(newStatus)
                    .reason(truncate(reason, 1000))
                    .userId(userId)
                    .success(true)
                    .timestamp(Instant.now())
                    .build();

            enrichWithRequestContext(auditLog);
            auditLogRepository.save(auditLog);

            log.debug("Audit: {} status change {} -> {} for {}",
                    entityType, oldStatus, newStatus, entityId);
        } catch (Exception e) {
            log.error("Failed to create audit log for {} status change: {}", entityType, entityId, e);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logFailedAttempt(String entityType, UUID entityId, String reason,
                                 String errorCode, UUID userId) {
        try {
            AuditLogEntity auditLog = AuditLogEntity.builder()
                    .entityType(entityType)
                    .entityId(entityId != null ? entityId.toString() : null)
                    .action(AuditAction.FAILED_ATTEMPT)
                    .reason(truncate(reason, 1000))
                    .errorCode(errorCode)
                    .userId(userId)
                    .success(false)
                    .timestamp(Instant.now())
                    .build();

            enrichWithRequestContext(auditLog);
            auditLogRepository.save(auditLog);

            log.debug("Audit: {} failed attempt [{}] for {}", entityType, errorCode, entityId);
        } catch (Exception e) {
            log.error("Failed to create audit log for {} failed attempt: {}", entityType, entityId, e);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logWebhookReceived(String webhookId, String provider, String eventType,
                                   boolean success, String errorMessage) {
        try {
            AuditLogEntity auditLog = AuditLogEntity.builder()
                    .entityType("Webhook")
                    .entityId(webhookId)
                    .action(AuditAction.WEBHOOK_RECEIVED)
                    .provider(provider)
                    .newStatus(eventType)
                    .reason(success ? null : truncate(errorMessage, 1000))
                    .success(success)
                    .timestamp(Instant.now())
                    .build();

            enrichWithRequestContext(auditLog);
            auditLogRepository.save(auditLog);

            log.debug("Audit: Webhook {} from {} - {} (success={})",
                    webhookId, provider, eventType, success);
        } catch (Exception e) {
            log.error("Failed to create audit log for webhook {}: {}", webhookId, e.getMessage());
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logProviderInteraction(String operation, String provider, UUID sessionId,
                                       boolean success, long duration, String errorCode) {
        try {
            AuditLogEntity auditLog = AuditLogEntity.builder()
                    .entityType("ProviderInteraction")
                    .entityId(sessionId != null ? sessionId.toString() : null)
                    .action(AuditAction.PROVIDER_INTERACTION)
                    .provider(provider)
                    .newStatus(operation)
                    .durationMs(duration)
                    .errorCode(errorCode)
                    .success(success)
                    .timestamp(Instant.now())
                    .build();

            enrichWithRequestContext(auditLog);
            auditLogRepository.save(auditLog);

            log.debug("Audit: Provider {} {} - {} ({}ms, success={})",
                    provider, operation, sessionId, duration, success);
        } catch (Exception e) {
            log.error("Failed to create audit log for provider interaction: {}", e.getMessage());
        }
    }

    private String serializeToJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            String json = objectMapper.writeValueAsString(obj);
            // Truncate if too large
            return truncate(json, 10000);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize object to JSON: {}", e.getMessage());
            return obj.toString();
        }
    }

    private void enrichWithRequestContext(AuditLogEntity auditLog) {
        try {
            // Get correlation ID from MDC first
            String correlationId = MDC.get("correlationId");
            if (correlationId != null) {
                auditLog.setCorrelationId(correlationId);
            }

            // Try to get request context
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();

                // IP address
                String ipAddress = getClientIpAddress(request);
                auditLog.setIpAddress(ipAddress);

                // User agent (truncated)
                String userAgent = request.getHeader("User-Agent");
                auditLog.setUserAgent(truncate(userAgent, 500));

                // Correlation ID from header if not in MDC
                if (auditLog.getCorrelationId() == null) {
                    String headerCorrelationId = request.getHeader("X-Correlation-ID");
                    if (headerCorrelationId == null) {
                        headerCorrelationId = request.getHeader("X-Request-ID");
                    }
                    auditLog.setCorrelationId(headerCorrelationId);
                }
            }
        } catch (Exception e) {
            log.debug("Could not enrich audit log with request context: {}", e.getMessage());
        }
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String[] headerNames = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP"
        };

        for (String header : headerNames) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For can contain multiple IPs; take the first
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }

        return request.getRemoteAddr();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}

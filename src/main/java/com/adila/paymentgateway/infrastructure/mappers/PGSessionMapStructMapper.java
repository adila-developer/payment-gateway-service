package com.adila.paymentgateway.infrastructure.mappers;

import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.valueobjects.*;
import com.adila.paymentgateway.infrastructure.persistence.PGSessionEntity;
import org.mapstruct.*;

import java.util.UUID;

/**
 * MapStruct mapper for converting between PaymentSession domain aggregate and PGSessionEntity.
 * Replaces manual PGSessionMapper with compile-time generated mapping code.
 */
@Mapper(componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
        unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PGSessionMapStructMapper {

    // ==================== Domain to Entity ====================

    @Mapping(target = "sessionId", source = "sessionId", qualifiedByName = "sessionIdToString")
    @Mapping(target = "provider", source = "provider", qualifiedByName = "providerTypeToString")
    @Mapping(target = "transactionId", source = "transactionId", qualifiedByName = "uuidToString")
    @Mapping(target = "walletId", source = "walletId", qualifiedByName = "uuidToString")
    @Mapping(target = "userId", source = "userId", qualifiedByName = "uuidToString")
    @Mapping(target = "amountMinor", source = "amount", qualifiedByName = "moneyToMinorUnits")
    @Mapping(target = "currency", source = "amount.currency")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    @Mapping(target = "providerOrderId", source = "providerOrderId", qualifiedByName = "providerOrderIdToString")
    @Mapping(target = "approveUrl", source = "approveUrl", qualifiedByName = "approveUrlToString")
    @Mapping(target = "providerAuthId", source = "providerRef.authorizationId")
    @Mapping(target = "providerCaptureId", source = "providerRef.captureId")
    @Mapping(target = "failureReason", source = "failureReason", qualifiedByName = "reasonCodeToString")
    @Mapping(target = "idempotencyKey", source = "idempotencyKey", qualifiedByName = "idempotencyKeyToString")
    PGSessionEntity toEntity(PaymentSession session);

    // ==================== Entity to Domain ====================

    @Mapping(target = "sessionId", source = "sessionId", qualifiedByName = "stringToSessionId")
    @Mapping(target = "provider", source = "provider", qualifiedByName = "stringToProviderType")
    @Mapping(target = "transactionId", source = "transactionId", qualifiedByName = "stringToUuid")
    @Mapping(target = "walletId", source = "walletId", qualifiedByName = "stringToUuid")
    @Mapping(target = "userId", source = "userId", qualifiedByName = "stringToUuid")
    @Mapping(target = "amount", source = ".", qualifiedByName = "entityToMoney")
    @Mapping(target = "status", source = "status", qualifiedByName = "stringToStatus")
    @Mapping(target = "providerOrderId", source = "providerOrderId", qualifiedByName = "stringToProviderOrderId")
    @Mapping(target = "approveUrl", source = "approveUrl", qualifiedByName = "stringToApproveUrl")
    @Mapping(target = "providerRef", source = ".", qualifiedByName = "entityToProviderRef")
    @Mapping(target = "failureReason", source = "failureReason", qualifiedByName = "stringToReasonCode")
    @Mapping(target = "idempotencyKey", source = "idempotencyKey", qualifiedByName = "stringToIdempotencyKey")
    @Mapping(target = "domainEvents", ignore = true)
    @Mapping(target = "redirectStep", ignore = true)
    @Mapping(target = "threeDSChallenge", ignore = true)
    PaymentSession toDomain(PGSessionEntity entity);

    // ==================== Custom Mapping Methods ====================

    @Named("sessionIdToString")
    default String sessionIdToString(SessionId sessionId) {
        return sessionId != null ? sessionId.toString() : null;
    }

    @Named("stringToSessionId")
    default SessionId stringToSessionId(String value) {
        return value != null ? SessionId.from(value) : null;
    }

    @Named("providerTypeToString")
    default String providerTypeToString(ProviderType type) {
        return type != null ? type.name() : null;
    }

    @Named("stringToProviderType")
    default ProviderType stringToProviderType(String value) {
        return value != null ? ProviderType.valueOf(value) : null;
    }

    @Named("uuidToString")
    default String uuidToString(UUID uuid) {
        return uuid != null ? uuid.toString() : null;
    }

    @Named("stringToUuid")
    default UUID stringToUuid(String value) {
        return value != null ? UUID.fromString(value) : null;
    }

    @Named("moneyToMinorUnits")
    default Long moneyToMinorUnits(Money money) {
        return money != null ? money.toMinorUnits() : null;
    }

    @Named("entityToMoney")
    default Money entityToMoney(PGSessionEntity entity) {
        if (entity.getAmountMinor() == null || entity.getCurrency() == null) {
            return null;
        }
        return Money.fromMinorUnits(entity.getAmountMinor(), entity.getCurrency());
    }

    @Named("statusToString")
    default String statusToString(Status status) {
        return status != null ? status.name() : null;
    }

    @Named("stringToStatus")
    default Status stringToStatus(String value) {
        return value != null ? Status.valueOf(value) : null;
    }

    @Named("providerOrderIdToString")
    default String providerOrderIdToString(ProviderOrderId orderId) {
        return orderId != null ? orderId.value() : null;
    }

    @Named("stringToProviderOrderId")
    default ProviderOrderId stringToProviderOrderId(String value) {
        return value != null ? ProviderOrderId.from(value) : null;
    }

    @Named("approveUrlToString")
    default String approveUrlToString(ApproveUrl url) {
        return url != null ? url.value() : null;
    }

    @Named("stringToApproveUrl")
    default ApproveUrl stringToApproveUrl(String value) {
        return value != null ? ApproveUrl.from(value) : null;
    }

    @Named("entityToProviderRef")
    default ProviderRef entityToProviderRef(PGSessionEntity entity) {
        if (entity.getProviderAuthId() == null && entity.getProviderCaptureId() == null) {
            return null;
        }
        return new ProviderRef(
                entity.getProviderAuthId(),
                entity.getProviderCaptureId(),
                null
        );
    }

    @Named("reasonCodeToString")
    default String reasonCodeToString(ReasonCode code) {
        return code != null ? code.name() : null;
    }

    @Named("stringToReasonCode")
    default ReasonCode stringToReasonCode(String value) {
        return value != null ? ReasonCode.valueOf(value) : null;
    }

    @Named("idempotencyKeyToString")
    default String idempotencyKeyToString(IdempotencyKey key) {
        return key != null ? key.value() : null;
    }

    @Named("stringToIdempotencyKey")
    default IdempotencyKey stringToIdempotencyKey(String value) {
        return value != null ? IdempotencyKey.from(value) : null;
    }
}

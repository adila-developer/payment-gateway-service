package com.adila.paymentgateway.presentation.mappers;

import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.valueobjects.*;
import com.adila.paymentgateway.presentation.dtos.PaymentSessionResponse;
import org.mapstruct.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * MapStruct mapper for converting PaymentSession domain aggregate to response DTOs.
 * Used in presentation layer to decouple API responses from domain model.
 */
@Mapper(componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface PaymentSessionDtoMapper {

    @Mapping(target = "sessionId", source = "sessionId", qualifiedByName = "sessionIdToString")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    @Mapping(target = "provider", source = "provider", qualifiedByName = "providerToString")
    @Mapping(target = "amount", source = "amount", qualifiedByName = "moneyToAmount")
    @Mapping(target = "currency", source = "amount.currency")
    @Mapping(target = "providerOrderId", source = "providerOrderId", qualifiedByName = "providerOrderIdToString")
    @Mapping(target = "providerCaptureId", source = "providerRef.captureId")
    @Mapping(target = "failureReason", source = "failureReason", qualifiedByName = "reasonCodeToString")
    PaymentSessionResponse toResponse(PaymentSession session);

    @Named("sessionIdToString")
    default String sessionIdToString(SessionId sessionId) {
        return sessionId != null ? sessionId.value().toString() : null;
    }

    @Named("statusToString")
    default String statusToString(Status status) {
        return status != null ? status.name() : null;
    }

    @Named("providerToString")
    default String providerToString(ProviderType type) {
        return type != null ? type.name() : null;
    }

    @Named("moneyToAmount")
    default BigDecimal moneyToAmount(Money money) {
        return money != null ? money.amount() : null;
    }

    @Named("providerOrderIdToString")
    default String providerOrderIdToString(ProviderOrderId orderId) {
        return orderId != null ? orderId.value() : null;
    }

    @Named("reasonCodeToString")
    default String reasonCodeToString(ReasonCode code) {
        return code != null ? code.name() : null;
    }
}

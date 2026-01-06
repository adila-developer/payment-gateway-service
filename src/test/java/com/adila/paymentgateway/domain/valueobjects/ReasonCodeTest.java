package com.adila.paymentgateway.domain.valueobjects;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ReasonCode Value Object")
class ReasonCodeTest {

    @Test
    @DisplayName("should map INSTRUMENT_DECLINED from PayPal error")
    void shouldMapInstrumentDeclined() {
        ReasonCode code = ReasonCode.fromPayPalError("INSTRUMENT_DECLINED");
        assertThat(code).isEqualTo(ReasonCode.CARD_DECLINED);
    }

    @Test
    @DisplayName("should map PAYER_ACTION_REQUIRED from PayPal error")
    void shouldMapPayerActionRequired() {
        ReasonCode code = ReasonCode.fromPayPalError("PAYER_ACTION_REQUIRED");
        assertThat(code).isEqualTo(ReasonCode.CARD_DECLINED);
    }

    @Test
    @DisplayName("should map INSUFFICIENT_FUNDS from PayPal error")
    void shouldMapInsufficientFunds() {
        ReasonCode code = ReasonCode.fromPayPalError("INSUFFICIENT_FUNDS");
        assertThat(code).isEqualTo(ReasonCode.INSUFFICIENT_FUNDS);
    }

    @Test
    @DisplayName("should map TRANSACTION_REFUSED from PayPal error")
    void shouldMapTransactionRefused() {
        ReasonCode code = ReasonCode.fromPayPalError("TRANSACTION_REFUSED");
        assertThat(code).isEqualTo(ReasonCode.FRAUD_DETECTED);
    }

    @Test
    @DisplayName("should map ORDER_NOT_APPROVED from PayPal error")
    void shouldMapOrderNotApproved() {
        ReasonCode code = ReasonCode.fromPayPalError("ORDER_NOT_APPROVED");
        assertThat(code).isEqualTo(ReasonCode.USER_CANCELLED);
    }

    @Test
    @DisplayName("should map INTERNAL_SERVER_ERROR from PayPal error")
    void shouldMapInternalServerError() {
        ReasonCode code = ReasonCode.fromPayPalError("INTERNAL_SERVER_ERROR");
        assertThat(code).isEqualTo(ReasonCode.PROVIDER_ERROR);
    }

    @Test
    @DisplayName("should map unknown error to UNKNOWN")
    void shouldMapUnknownErrorToUnknown() {
        ReasonCode code = ReasonCode.fromPayPalError("UNKNOWN_ERROR_CODE");
        assertThat(code).isEqualTo(ReasonCode.UNKNOWN);
    }

    @Test
    @DisplayName("should map null to UNKNOWN")
    void shouldMapNullToUnknown() {
        ReasonCode code = ReasonCode.fromPayPalError(null);
        assertThat(code).isEqualTo(ReasonCode.UNKNOWN);
    }
}

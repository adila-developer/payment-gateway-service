package com.adila.paymentgateway.application.exception;

/**
 * Exception for payment provider errors (PayPal, Stripe, etc.).
 */
public class ProviderException extends PaymentGatewayException {

    private final String providerName;
    private final String providerErrorCode;

    public ProviderException(ErrorCode errorCode, String providerName, String details) {
        super(errorCode, details);
        this.providerName = providerName;
        this.providerErrorCode = null;
    }

    public ProviderException(ErrorCode errorCode, String providerName, String details, Throwable cause) {
        super(errorCode, details, cause);
        this.providerName = providerName;
        this.providerErrorCode = null;
    }

    public ProviderException(ErrorCode errorCode, String providerName, String providerErrorCode, String details) {
        super(errorCode, details);
        this.providerName = providerName;
        this.providerErrorCode = providerErrorCode;
    }

    public String getProviderName() {
        return providerName;
    }

    public String getProviderErrorCode() {
        return providerErrorCode;
    }

    /**
     * Create a generic provider error.
     */
    public static ProviderException error(String providerName, String details, Throwable cause) {
        return new ProviderException(ErrorCode.PROVIDER_ERROR, providerName, details, cause);
    }

    /**
     * Create a provider timeout error.
     */
    public static ProviderException timeout(String providerName, String details) {
        return new ProviderException(ErrorCode.PROVIDER_TIMEOUT, providerName, details);
    }

    /**
     * Create a provider unavailable error.
     */
    public static ProviderException unavailable(String providerName, String details) {
        return new ProviderException(ErrorCode.PROVIDER_UNAVAILABLE, providerName, details);
    }

    /**
     * Create an invalid response error.
     */
    public static ProviderException invalidResponse(String providerName, String details) {
        return new ProviderException(ErrorCode.PROVIDER_INVALID_RESPONSE, providerName, details);
    }
}

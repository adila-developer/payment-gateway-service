package com.adila.paymentgateway.application.policies;

import com.adila.paymentgateway.domain.valueobjects.Signature;

/**
 * Policy interface for webhook signature verification.
 */
public interface SignatureVerificationPolicy {

    /**
     * Verify webhook signature.
     *
     * @param signature The signature data from headers
     * @param payload   The raw webhook body
     * @param secret    The webhook secret
     * @return true if signature is valid
     */
    boolean verify(Signature signature, String payload, String secret);
}

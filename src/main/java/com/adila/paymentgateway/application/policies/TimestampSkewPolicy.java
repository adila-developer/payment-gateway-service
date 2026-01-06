package com.adila.paymentgateway.application.policies;

/**
 * Policy interface for webhook timestamp validation.
 */
public interface TimestampSkewPolicy {

    /**
     * Check if timestamp is within allowed threshold.
     *
     * @param timestamp The webhook timestamp
     * @return true if within threshold
     */
    boolean isWithinThreshold(String timestamp);

    /**
     * Get skew in seconds.
     *
     * @param timestamp The webhook timestamp
     * @return Skew in seconds (positive = future, negative = past)
     */
    int getSkewSeconds(String timestamp);

    /**
     * Get the maximum allowed skew in seconds.
     */
    int getMaxAllowedSkewSeconds();
}

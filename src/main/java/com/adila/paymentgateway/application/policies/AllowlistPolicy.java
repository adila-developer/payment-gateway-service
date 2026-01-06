package com.adila.paymentgateway.application.policies;

/**
 * Policy interface for URL and IP allowlist validation.
 */
public interface AllowlistPolicy {

    /**
     * Check if IP address is allowed.
     *
     * @param ipAddress The source IP address
     * @return true if allowed
     */
    boolean isIpAllowed(String ipAddress);

    /**
     * Check if callback URL is allowed.
     *
     * @param url The callback URL
     * @return true if allowed
     */
    boolean isUrlAllowed(String url);

    /**
     * Add URL to allowlist.
     */
    void allowUrl(String url);

    /**
     * Add IP to allowlist.
     */
    void allowIp(String ipAddress);
}

package com.adila.paymentgateway.domain.entities;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Map;

/**
 * Entity representing a redirect step in the payment flow.
 * Contains URL, HTTP method, and parameters for redirecting user to provider.
 */
@Getter
@Builder
public class RedirectStep {

    private final String url;
    private final String method;
    private final Map<String, String> params;
    private final Instant expiresAt;

    /**
     * Build redirect URL with parameters.
     */
    public String buildRedirect() {
        if (params == null || params.isEmpty()) {
            return url;
        }

        StringBuilder sb = new StringBuilder(url);
        if (!url.contains("?")) {
            sb.append("?");
        } else {
            sb.append("&");
        }

        params.forEach((key, value) -> sb.append(key).append("=").append(value).append("&"));

        // Remove trailing &
        return sb.substring(0, sb.length() - 1);
    }

    /**
     * Check if the redirect step has expired.
     */
    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    /**
     * Create a simple GET redirect.
     */
    public static RedirectStep get(String url, Instant expiresAt) {
        return RedirectStep.builder()
                .url(url)
                .method("GET")
                .expiresAt(expiresAt)
                .build();
    }

    /**
     * Create a POST redirect with parameters.
     */
    public static RedirectStep post(String url, Map<String, String> params, Instant expiresAt) {
        return RedirectStep.builder()
                .url(url)
                .method("POST")
                .params(params)
                .expiresAt(expiresAt)
                .build();
    }
}

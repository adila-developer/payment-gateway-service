package com.adila.paymentgateway.domain.entities;

import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Entity storing provider authentication credentials.
 * Actual secrets are stored in vault, this holds references.
 */
@Getter
@Builder
public class ProviderCredential {

    /**
     * Payment provider.
     */
    private final ProviderType provider;

    /**
     * Key identifier (e.g., PayPal Client ID).
     */
    private final String keyId;

    /**
     * Reference to secret in vault (NOT the actual secret).
     */
    private final String secretRef;

    /**
     * Whether this credential is active.
     */
    private boolean active;

    /**
     * When the credential was last rotated.
     */
    private Instant rotatedAt;

    /**
     * Deactivate this credential.
     */
    public void deactivate() {
        this.active = false;
    }

    /**
     * Record credential rotation.
     */
    public void recordRotation() {
        this.rotatedAt = Instant.now();
    }

    /**
     * Check if credential needs rotation (older than specified days).
     */
    public boolean needsRotation(int maxAgeDays) {
        if (rotatedAt == null) {
            return true;
        }
        return rotatedAt.isBefore(Instant.now().minusSeconds(maxAgeDays * 24L * 60 * 60));
    }
}

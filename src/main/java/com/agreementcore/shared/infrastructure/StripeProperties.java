package com.agreementcore.shared.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agreement-core.stripe")
public record StripeProperties(String secretKey, String webhookSecret, String successUrl, String cancelUrl) {
    public boolean configured() {
        return secretKey != null && !secretKey.isBlank();
    }
}

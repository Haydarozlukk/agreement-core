package com.agreementcore.shared.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agreement-core.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
    public JwtProperties {
        if (expirationMinutes <= 0) {
            expirationMinutes = 60;
        }
    }
}

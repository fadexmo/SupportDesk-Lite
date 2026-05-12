package com.fadesmo.supportdesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "supportdesk.jwt")
public record JwtProperties(
        String issuer,
        String secret,
        long expirationMinutes
) {
}

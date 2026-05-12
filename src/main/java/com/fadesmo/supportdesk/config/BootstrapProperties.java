package com.fadesmo.supportdesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "supportdesk.bootstrap")
public record BootstrapProperties(
        String adminEmail,
        String adminPassword,
        String adminFullName
) {
}

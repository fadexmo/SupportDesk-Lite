package com.fadesmo.supportdesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "supportdesk.sla")
public record SlaProperties(
        long lowHours,
        long mediumHours,
        long highHours,
        long urgentHours
) {
}

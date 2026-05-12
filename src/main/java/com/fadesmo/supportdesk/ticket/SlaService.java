package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.config.SlaProperties;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class SlaService {

    private final SlaProperties properties;

    public SlaService(SlaProperties properties) {
        this.properties = properties;
    }

    public LocalDateTime dueAt(TicketPriority priority) {
        LocalDateTime now = LocalDateTime.now();
        return switch (priority) {
            case LOW -> now.plusHours(properties.lowHours());
            case MEDIUM -> now.plusHours(properties.mediumHours());
            case HIGH -> now.plusHours(properties.highHours());
            case URGENT -> now.plusHours(properties.urgentHours());
        };
    }
}

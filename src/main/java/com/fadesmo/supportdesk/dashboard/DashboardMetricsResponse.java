package com.fadesmo.supportdesk.dashboard;

import com.fadesmo.supportdesk.ticket.TicketPriority;
import com.fadesmo.supportdesk.ticket.TicketStatus;
import java.util.Map;

public record DashboardMetricsResponse(
        long totalTickets,
        long openTickets,
        long overdueTickets,
        double averageResolutionHours,
        Map<TicketStatus, Long> ticketsByStatus,
        Map<TicketPriority, Long> ticketsByPriority
) {
}

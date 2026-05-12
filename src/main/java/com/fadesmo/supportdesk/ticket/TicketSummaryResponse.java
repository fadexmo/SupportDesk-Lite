package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.user.UserResponse;
import java.time.LocalDateTime;

public record TicketSummaryResponse(
        Long id,
        String title,
        TicketPriority priority,
        TicketStatus status,
        UserResponse reporter,
        UserResponse assignedAgent,
        LocalDateTime dueAt,
        boolean overdue,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static TicketSummaryResponse from(Ticket ticket) {
        return new TicketSummaryResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getPriority(),
                ticket.getStatus(),
                UserResponse.from(ticket.getReporter()),
                ticket.getAssignedAgent() == null ? null : UserResponse.from(ticket.getAssignedAgent()),
                ticket.getDueAt(),
                isOverdue(ticket),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }

    private static boolean isOverdue(Ticket ticket) {
        return ticket.getResolvedAt() == null && ticket.getDueAt().isBefore(LocalDateTime.now());
    }
}

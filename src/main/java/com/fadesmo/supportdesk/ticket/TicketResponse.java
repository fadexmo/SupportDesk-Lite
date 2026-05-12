package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.user.Role;
import com.fadesmo.supportdesk.user.User;
import java.time.LocalDateTime;
import java.util.List;

public record TicketResponse(
        TicketSummaryResponse ticket,
        String description,
        LocalDateTime resolvedAt,
        List<TicketCommentResponse> comments,
        List<TicketStatusHistoryResponse> statusHistory
) {

    public static TicketResponse from(Ticket ticket, User viewer) {
        boolean canSeeInternalNotes = viewer.getRole() == Role.ADMIN || viewer.getRole() == Role.AGENT;
        List<TicketCommentResponse> comments = ticket.getComments().stream()
                .filter(comment -> canSeeInternalNotes || !comment.isInternalNote())
                .map(TicketCommentResponse::from)
                .toList();

        List<TicketStatusHistoryResponse> history = ticket.getStatusHistory().stream()
                .map(TicketStatusHistoryResponse::from)
                .toList();

        return new TicketResponse(
                TicketSummaryResponse.from(ticket),
                ticket.getDescription(),
                ticket.getResolvedAt(),
                comments,
                history);
    }
}

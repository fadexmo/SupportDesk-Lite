package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.user.UserResponse;
import java.time.LocalDateTime;

public record TicketStatusHistoryResponse(
        Long id,
        TicketStatus fromStatus,
        TicketStatus toStatus,
        UserResponse changedBy,
        String note,
        LocalDateTime changedAt
) {

    public static TicketStatusHistoryResponse from(TicketStatusHistory history) {
        return new TicketStatusHistoryResponse(
                history.getId(),
                history.getFromStatus(),
                history.getToStatus(),
                UserResponse.from(history.getChangedBy()),
                history.getNote(),
                history.getChangedAt());
    }
}

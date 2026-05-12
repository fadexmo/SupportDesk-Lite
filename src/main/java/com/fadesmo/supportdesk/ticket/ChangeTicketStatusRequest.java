package com.fadesmo.supportdesk.ticket;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeTicketStatusRequest(
        @NotNull TicketStatus status,
        @Size(max = 500) String note
) {
}

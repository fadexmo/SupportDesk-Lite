package com.fadesmo.supportdesk.ticket;

import jakarta.validation.constraints.NotNull;

public record AssignTicketRequest(
        @NotNull Long agentId
) {
}

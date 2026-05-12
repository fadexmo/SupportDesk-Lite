package com.fadesmo.supportdesk.ticket;

import com.fadesmo.supportdesk.user.UserResponse;
import java.time.LocalDateTime;

public record TicketCommentResponse(
        Long id,
        UserResponse author,
        String body,
        boolean internalNote,
        LocalDateTime createdAt
) {

    public static TicketCommentResponse from(TicketComment comment) {
        return new TicketCommentResponse(
                comment.getId(),
                UserResponse.from(comment.getAuthor()),
                comment.getBody(),
                comment.isInternalNote(),
                comment.getCreatedAt());
    }
}

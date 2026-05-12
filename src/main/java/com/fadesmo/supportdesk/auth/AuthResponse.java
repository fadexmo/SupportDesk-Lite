package com.fadesmo.supportdesk.auth;

import com.fadesmo.supportdesk.user.UserResponse;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInMinutes,
        UserResponse user
) {
}

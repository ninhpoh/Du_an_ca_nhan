package com.backend.auth.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserSummaryDto user
) {
}

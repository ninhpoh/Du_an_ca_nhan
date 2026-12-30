package com.backend.auth.dto;

public record UserSummaryDto(
        Long id,
        String fullName,
        String email,
        String status
) {
}

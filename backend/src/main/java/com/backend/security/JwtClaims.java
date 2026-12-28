package com.backend.security;

public record JwtClaims(Long userId, String email, TokenType type) {
}

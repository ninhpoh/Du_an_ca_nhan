package com.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.backend.common.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-at-least-32-bytes-long-2026";
    private static final String OTHER_SECRET = "other-secret-key-at-least-32-bytes-long-2026";

    private JwtService createJwtService(String secret, long accessExpMs, long refreshExpMs) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setAccessExpirationMs(accessExpMs);
        properties.setRefreshExpirationMs(refreshExpMs);
        return new JwtService(properties);
    }

    @Test
    void shouldGenerateAndValidateAccessToken() {
        JwtService jwtService = createJwtService(SECRET, 900_000L, 604_800_000L);

        String token = jwtService.generateAccessToken(42L, "user@example.com");
        JwtClaims claims = jwtService.parseAndValidate(token, TokenType.ACCESS);

        assertThat(claims.userId()).isEqualTo(42L);
        assertThat(claims.email()).isEqualTo("user@example.com");
        assertThat(claims.type()).isEqualTo(TokenType.ACCESS);
    }

    @Test
    void shouldGenerateAndValidateRefreshToken() {
        JwtService jwtService = createJwtService(SECRET, 900_000L, 604_800_000L);

        String token = jwtService.generateRefreshToken(42L, "user@example.com");
        JwtClaims claims = jwtService.parseAndValidate(token, TokenType.REFRESH);

        assertThat(claims.userId()).isEqualTo(42L);
        assertThat(claims.email()).isEqualTo("user@example.com");
        assertThat(claims.type()).isEqualTo(TokenType.REFRESH);
    }

    @Test
    void shouldRejectRefreshTokenWhenAccessTokenExpected() {
        JwtService jwtService = createJwtService(SECRET, 900_000L, 604_800_000L);
        String refreshToken = jwtService.generateRefreshToken(42L, "user@example.com");

        assertThatThrownBy(() -> jwtService.parseAndValidate(refreshToken, TokenType.ACCESS))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void shouldRejectExpiredToken() {
        JwtService jwtService = createJwtService(SECRET, -1_000L, 604_800_000L);
        String expiredToken = jwtService.generateAccessToken(42L, "user@example.com");

        assertThatThrownBy(() -> jwtService.parseAndValidate(expiredToken, TokenType.ACCESS))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void shouldRejectTokenWithInvalidSignature() {
        JwtService signer = createJwtService(SECRET, 900_000L, 604_800_000L);
        JwtService verifier = createJwtService(OTHER_SECRET, 900_000L, 604_800_000L);
        String token = signer.generateAccessToken(42L, "user@example.com");

        assertThatThrownBy(() -> verifier.parseAndValidate(token, TokenType.ACCESS))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void shouldFailFastWhenSecretIsMissingOrTooShort() {
        assertThatThrownBy(() -> createJwtService("", 900_000L, 604_800_000L))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> createJwtService("too-short-secret", 900_000L, 604_800_000L))
                .isInstanceOf(IllegalStateException.class);
    }
}

package com.backend.security;

import com.backend.common.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32;

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        String secret = properties.getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured and non-blank");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 bytes long");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(Long userId, String email) {
        return generateToken(userId, email, TokenType.ACCESS, properties.getAccessExpirationMs());
    }

    public String generateRefreshToken(Long userId, String email) {
        return generateToken(userId, email, TokenType.REFRESH, properties.getRefreshExpirationMs());
    }

    public JwtClaims parseAndValidate(String token, TokenType expectedType) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("Token không hợp lệ hoặc đã hết hạn");
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String subject = claims.getSubject();
            String email = claims.get("email", String.class);
            String typeClaim = claims.get("type", String.class);
            if (subject == null || email == null || typeClaim == null) {
                throw new UnauthorizedException("Token không hợp lệ hoặc đã hết hạn");
            }

            TokenType actualType = TokenType.fromValue(typeClaim);
            if (actualType != expectedType) {
                throw new UnauthorizedException("Token không đúng loại yêu cầu");
            }

            Long userId = Long.parseLong(subject);
            return new JwtClaims(userId, email, actualType);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException("Token không hợp lệ hoặc đã hết hạn");
        }
    }

    private String generateToken(Long userId, String email, TokenType type, long expirationMs) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(expirationMs);
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("type", type.value())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }
}

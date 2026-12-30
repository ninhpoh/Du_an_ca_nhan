package com.backend.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.auth.dto.AuthResponse;
import com.backend.auth.dto.LoginRequest;
import com.backend.auth.dto.RefreshTokenRequest;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.UnauthorizedException;
import com.backend.security.JwtClaims;
import com.backend.security.JwtService;
import com.backend.security.TokenType;
import com.backend.user.entity.AppUser;
import com.backend.user.repository.AppUserRepository;
import com.backend.user.repository.UserPreferenceRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceLoginTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private UserPreferenceRepository userPreferenceRepository;

    @Mock
    private JwtService jwtService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(
                appUserRepository,
                userPreferenceRepository,
                passwordEncoder,
                jwtService
        );
    }

    @Test
    void shouldLoginSuccessfullyWithNormalizedEmailAndReturnTokens() {
        AppUser user = createActiveUser(10L, "traveler@example.com", "Password123!");
        when(appUserRepository.findByEmail("traveler@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(10L, "traveler@example.com")).thenReturn("new-access");
        when(jwtService.generateRefreshToken(10L, "traveler@example.com")).thenReturn("new-refresh");

        AuthResponse response = authService.login(new LoginRequest("  Traveler@Example.COM ", "Password123!"));

        assertThat(response.accessToken()).isEqualTo("new-access");
        assertThat(response.refreshToken()).isEqualTo("new-refresh");
        assertThat(response.user().id()).isEqualTo(10L);
        assertThat(response.user().email()).isEqualTo("traveler@example.com");
        assertThat(response.user().status()).isEqualTo("ACTIVE");
    }

    @Test
    void shouldThrowGenericUnauthorizedWhenEmailNotFound() {
        when(appUserRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("missing@example.com", "Password123!")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Email hoặc mật khẩu không chính xác");

        verify(jwtService, never()).generateAccessToken(any(), any());
    }

    @Test
    void shouldThrowIdenticalGenericUnauthorizedWhenPasswordWrong() {
        AppUser user = createActiveUser(10L, "traveler@example.com", "Password123!");
        when(appUserRepository.findByEmail("traveler@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("traveler@example.com", "WrongPass!")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Email hoặc mật khẩu không chính xác");

        verify(jwtService, never()).generateAccessToken(any(), any());
    }

    @Test
    void shouldThrowForbiddenWhenUserIsNotActive() {
        AppUser user = createActiveUser(10L, "locked@example.com", "Password123!");
        user.setStatus("LOCKED");
        when(appUserRepository.findByEmail("locked@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("locked@example.com", "Password123!")))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Tài khoản đã bị vô hiệu hóa");

        verify(jwtService, never()).generateAccessToken(any(), any());
    }

    @Test
    void shouldRefreshTokensWhenRefreshTokenValidAndUserActive() {
        AppUser user = createActiveUser(10L, "traveler@example.com", "Password123!");
        when(jwtService.parseAndValidate("valid-refresh", TokenType.REFRESH))
                .thenReturn(new JwtClaims(10L, "traveler@example.com", TokenType.REFRESH));
        when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(10L, "traveler@example.com")).thenReturn("fresh-access");
        when(jwtService.generateRefreshToken(10L, "traveler@example.com")).thenReturn("fresh-refresh");

        AuthResponse response = authService.refresh(new RefreshTokenRequest("valid-refresh"));

        assertThat(response.accessToken()).isEqualTo("fresh-access");
        assertThat(response.refreshToken()).isEqualTo("fresh-refresh");
        assertThat(response.user().id()).isEqualTo(10L);
    }

    @Test
    void shouldRejectAccessTokenPassedToRefresh() {
        when(jwtService.parseAndValidate("access-token", TokenType.REFRESH))
                .thenThrow(new UnauthorizedException("Token không đúng loại yêu cầu"));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("access-token")))
                .isInstanceOf(UnauthorizedException.class);

        verify(appUserRepository, never()).findById(any());
    }

    @Test
    void shouldRejectRefreshWhenUserInactive() {
        AppUser user = createActiveUser(10L, "traveler@example.com", "Password123!");
        user.setStatus("DISABLED");
        when(jwtService.parseAndValidate("valid-refresh", TokenType.REFRESH))
                .thenReturn(new JwtClaims(10L, "traveler@example.com", TokenType.REFRESH));
        when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("valid-refresh")))
                .isInstanceOf(UnauthorizedException.class);

        verify(jwtService, never()).generateAccessToken(any(), any());
    }

    private AppUser createActiveUser(Long id, String email, String rawPassword) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setFullName("Traveler");
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setStatus("ACTIVE");
        return user;
    }
}

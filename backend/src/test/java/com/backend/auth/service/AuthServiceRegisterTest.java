package com.backend.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.auth.dto.AuthResponse;
import com.backend.auth.dto.RegisterRequest;
import com.backend.common.exception.DuplicateResourceException;
import com.backend.security.JwtService;
import com.backend.user.entity.AppUser;
import com.backend.user.entity.UserPreference;
import com.backend.user.repository.AppUserRepository;
import com.backend.user.repository.UserPreferenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceRegisterTest {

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
    void shouldRegisterUserWithBcryptHashDefaultPreferenceAndTokens() {
        RegisterRequest request = new RegisterRequest(
                "  Nguyen Van A  ",
                "  NguyenVanA@Example.COM ",
                "Password123!"
        );

        when(appUserRepository.existsByEmail("nguyenvana@example.com")).thenReturn(false);
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(invocation -> {
            AppUser u = invocation.getArgument(0);
            u.setId(42L);
            return u;
        });
        when(userPreferenceRepository.save(any(UserPreference.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateAccessToken(42L, "nguyenvana@example.com")).thenReturn("access-jwt");
        when(jwtService.generateRefreshToken(42L, "nguyenvana@example.com")).thenReturn("refresh-jwt");

        AuthResponse response = authService.register(request);

        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(userCaptor.capture());
        AppUser savedUser = userCaptor.getValue();

        assertThat(savedUser.getFullName()).isEqualTo("Nguyen Van A");
        assertThat(savedUser.getEmail()).isEqualTo("nguyenvana@example.com");
        assertThat(savedUser.getStatus()).isEqualTo("ACTIVE");
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("Password123!");
        assertThat(passwordEncoder.matches("Password123!", savedUser.getPasswordHash())).isTrue();

        ArgumentCaptor<UserPreference> prefCaptor = ArgumentCaptor.forClass(UserPreference.class);
        verify(userPreferenceRepository).save(prefCaptor.capture());
        assertThat(prefCaptor.getValue().getUser()).isSameAs(savedUser);
        assertThat(prefCaptor.getValue().getDefaultCurrency()).isEqualTo("VND");

        assertThat(response.accessToken()).isEqualTo("access-jwt");
        assertThat(response.refreshToken()).isEqualTo("refresh-jwt");
        assertThat(response.user().id()).isEqualTo(42L);
        assertThat(response.user().fullName()).isEqualTo("Nguyen Van A");
        assertThat(response.user().email()).isEqualTo("nguyenvana@example.com");
        assertThat(response.user().status()).isEqualTo("ACTIVE");
    }

    @Test
    void shouldThrowDuplicateResourceExceptionWhenNormalizedEmailExists() {
        RegisterRequest request = new RegisterRequest(
                "Existing User",
                "  USER@Example.COM ",
                "Password123!"
        );

        when(appUserRepository.existsByEmail("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .satisfies(ex -> {
                    DuplicateResourceException dup = (DuplicateResourceException) ex;
                    assertThat(dup.getField()).isEqualTo("email");
                });

        verify(appUserRepository, never()).save(any());
        verify(userPreferenceRepository, never()).save(any());
        verify(jwtService, never()).generateAccessToken(any(), any());
    }
}

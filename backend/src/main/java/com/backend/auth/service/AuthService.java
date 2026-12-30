package com.backend.auth.service;

import com.backend.auth.dto.AuthResponse;
import com.backend.auth.dto.LoginRequest;
import com.backend.auth.dto.RefreshTokenRequest;
import com.backend.auth.dto.RegisterRequest;
import com.backend.auth.dto.UserSummaryDto;
import com.backend.common.exception.DuplicateResourceException;
import com.backend.common.exception.ForbiddenException;
import com.backend.common.exception.UnauthorizedException;
import com.backend.security.JwtClaims;
import com.backend.security.JwtService;
import com.backend.security.TokenType;
import com.backend.user.entity.AppUser;
import com.backend.user.entity.UserPreference;
import com.backend.user.repository.AppUserRepository;
import com.backend.user.repository.UserPreferenceRepository;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String DEFAULT_STATUS = "ACTIVE";
    private static final String DEFAULT_CURRENCY = "VND";
    private static final String INVALID_CREDENTIALS_MESSAGE = "Email hoặc mật khẩu không chính xác";

    private final AppUserRepository appUserRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            AppUserRepository appUserRepository,
            UserPreferenceRepository userPreferenceRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.appUserRepository = appUserRepository;
        this.userPreferenceRepository = userPreferenceRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("email", "Email đã được sử dụng");
        }

        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(DEFAULT_STATUS);
        AppUser savedUser = appUserRepository.save(user);

        UserPreference preference = new UserPreference();
        preference.setUser(savedUser);
        preference.setDefaultCurrency(DEFAULT_CURRENCY);
        userPreferenceRepository.save(preference);

        return issueAuthResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        AppUser user = appUserRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        if (!DEFAULT_STATUS.equals(user.getStatus())) {
            throw new ForbiddenException("Tài khoản đã bị vô hiệu hóa");
        }

        return issueAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshTokenRequest request) {
        JwtClaims claims = jwtService.parseAndValidate(request.refreshToken(), TokenType.REFRESH);
        AppUser user = appUserRepository.findById(claims.userId())
                .filter(found -> DEFAULT_STATUS.equals(found.getStatus()))
                .orElseThrow(() -> new UnauthorizedException("Phiên đăng nhập không hợp lệ hoặc đã hết hạn"));

        return issueAuthResponse(user);
    }

    private AuthResponse issueAuthResponse(AppUser user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = jwtService.generateRefreshToken(user.getId(), user.getEmail());

        UserSummaryDto userSummary = new UserSummaryDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getStatus()
        );
        return new AuthResponse(accessToken, refreshToken, userSummary);
    }
}

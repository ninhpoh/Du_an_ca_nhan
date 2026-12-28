package com.backend.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.common.exception.GlobalExceptionHandler;
import com.backend.security.JwtAuthenticationFilter;
import com.backend.security.JwtPrincipal;
import com.backend.security.JwtProperties;
import com.backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(SecurityConfigTest.TestSecurityController.class)
@Import({
        SecurityConfigTest.TestSecurityController.class,
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Test
    void shouldPermitPublicAuthEndpointsWithoutToken() throws Exception {
        mockMvc.perform(get("/api/auth/ping"))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectPrivateEndpointWithoutTokenWith401Err004() throws Exception {
        mockMvc.perform(get("/api/private/ping"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldAllowPrivateEndpointWithValidAccessToken() throws Exception {
        String token = jwtService.generateAccessToken(99L, "traveler@example.com");

        mockMvc.perform(get("/api/private/ping")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(99));
    }

    @Test
    void shouldRejectExpiredOrInvalidBearerTokenWith401Err004() throws Exception {
        mockMvc.perform(get("/api/private/ping")
                        .header("Authorization", "Bearer invalid.token.here"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn403Err003WhenAccessDenied() throws Exception {
        String token = jwtService.generateAccessToken(99L, "traveler@example.com");

        mockMvc.perform(get("/api/private/admin")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @RestController
    static class TestSecurityController {

        @GetMapping("/api/auth/ping")
        String authPing() {
            return "ok";
        }

        @GetMapping("/api/private/ping")
        UserResponse privatePing(@AuthenticationPrincipal JwtPrincipal principal) {
            return new UserResponse(principal.userId(), principal.email());
        }

        @GetMapping("/api/private/admin")
        String adminOnly() {
            throw new AccessDeniedException("Forbidden");
        }
    }

    record UserResponse(Long userId, String email) {
    }
}

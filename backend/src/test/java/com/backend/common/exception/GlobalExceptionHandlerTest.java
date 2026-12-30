package com.backend.common.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.security.JwtAuthenticationFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(GlobalExceptionHandlerTest.TestErrorController.class)
@Import({GlobalExceptionHandlerTest.TestErrorController.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void shouldReturn400Err001WithDynamicFieldDetailsOnMethodArgumentNotValid() throws Exception {
        mockMvc.perform(post("/test/validate-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].field").value("email"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn400Err001WithDynamicParamNameOnConstraintViolation() throws Exception {
        mockMvc.perform(get("/test/validate-param").param("destination", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].field").value(containsString("destination")))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn400Err001OnMalformedJson() throws Exception {
        mockMvc.perform(post("/test/validate-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR-001"))
                .andExpect(jsonPath("$.details", hasSize(0)))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn404Err002OnResourceNotFound() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ERR-002"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn403Err003OnForbiddenAndAccessDenied() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());

        mockMvc.perform(get("/test/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ERR-003"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn401Err004OnUnauthorizedException() throws Exception {
        mockMvc.perform(get("/test/unauthorized"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR-004"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn500Err010OnDataAccessExceptionWithoutLeakingSql() throws Exception {
        mockMvc.perform(get("/test/db-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("ERR-010"))
                .andExpect(jsonPath("$.message").value(not(containsString("SELECT"))))
                .andExpect(jsonPath("$.message").value(not(containsString("app_user"))))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn503Err005OnAiServiceUnavailable() throws Exception {
        mockMvc.perform(get("/test/ai-unavailable"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ERR-005"))
                .andExpect(jsonPath("$.details", hasSize(0)))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn504Err005OnAiGatewayTimeout() throws Exception {
        mockMvc.perform(get("/test/ai-timeout"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.code").value("ERR-005"))
                .andExpect(jsonPath("$.details", hasSize(0)))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn502Err006WithDetailsOnAiSchemaValidationException() throws Exception {
        mockMvc.perform(get("/test/ai-schema-error"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("ERR-006"))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].field").value("days"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void shouldReturn409Err009WithDetailsOnScheduleConflictException() throws Exception {
        mockMvc.perform(get("/test/schedule-conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR-009"))
                .andExpect(jsonPath("$.details", hasSize(1)))
                .andExpect(jsonPath("$.details[0].field").value("startTime"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @RestController
    @Validated
    static class TestErrorController {

        @PostMapping("/test/validate-body")
        String validateBody(@Valid @RequestBody EmailRequest request) {
            return "ok";
        }

        @GetMapping("/test/validate-param")
        String validateParam(@RequestParam @NotBlank String destination) {
            return destination;
        }

        @GetMapping("/test/not-found")
        String notFound() {
            throw new ResourceNotFoundException("Không tìm thấy chuyến đi");
        }

        @GetMapping("/test/forbidden")
        String forbidden() {
            throw new ForbiddenException("Bạn không có quyền truy cập");
        }

        @GetMapping("/test/access-denied")
        String accessDenied() {
            throw new AccessDeniedException("Access denied");
        }

        @GetMapping("/test/unauthorized")
        String unauthorized() {
            throw new UnauthorizedException("Token hết hạn");
        }

        @GetMapping("/test/db-error")
        String dbError() {
            throw new DataIntegrityViolationException("could not execute statement; SQL [SELECT * FROM app_user]");
        }

        @GetMapping("/test/ai-unavailable")
        String aiUnavailable() {
            throw new AiServiceException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "ERR-005",
                    "Dịch vụ AI tạm thời không khả dụng"
            );
        }

        @GetMapping("/test/ai-timeout")
        String aiTimeout() {
            throw new AiServiceException(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "ERR-005",
                    "Dịch vụ AI không phản hồi"
            );
        }

        @GetMapping("/test/ai-schema-error")
        String aiSchemaError() {
            throw new AiSchemaValidationException(
                    "AI trả dữ liệu sai cấu trúc",
                    List.of(new ApiErrorResponse.FieldIssue("days", "Thiếu trường days"))
            );
        }

        @GetMapping("/test/schedule-conflict")
        String scheduleConflict() {
            throw new ScheduleConflictException("startTime", "BR-006: Thời gian hoạt động bị trùng lặp");
        }
    }

    record EmailRequest(@NotBlank(message = "Email không được để trống") String email) {
    }
}

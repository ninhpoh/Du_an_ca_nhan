package com.backend.common.exception;

import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(GeocodingException.class)
    public ResponseEntity<ApiErrorResponse> handleGeocodingException(GeocodingException ex) {
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), List.of());
    }

    @ExceptionHandler(AiServiceException.class)
    public ResponseEntity<ApiErrorResponse> handleAiServiceException(AiServiceException ex) {
        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), List.of());
    }

    @ExceptionHandler(AiSchemaValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleAiSchemaValidationException(AiSchemaValidationException ex) {
        log.warn("AI payload rejected with code {}: {}", ex.getErrorCode(), ex.getMessage());
        return buildResponse(HttpStatus.BAD_GATEWAY, ex.getErrorCode(), ex.getMessage(), ex.getDetails());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        List<ApiErrorResponse.FieldIssue> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ApiErrorResponse.FieldIssue(
                        fe.getField(),
                        fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "Dữ liệu không hợp lệ"
                ))
                .toList();
        return buildResponse(HttpStatus.BAD_REQUEST, "ERR-001", "Dữ liệu đầu vào không hợp lệ", details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        List<ApiErrorResponse.FieldIssue> details = ex.getConstraintViolations().stream()
                .map(cv -> new ApiErrorResponse.FieldIssue(
                        extractLeafPropertyName(cv.getPropertyPath().toString()),
                        cv.getMessage() != null ? cv.getMessage() : "Dữ liệu không hợp lệ"
                ))
                .toList();
        return buildResponse(HttpStatus.BAD_REQUEST, "ERR-001", "Dữ liệu đầu vào không hợp lệ", details);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleHandlerMethodValidation(HandlerMethodValidationException ex) {
        List<ApiErrorResponse.FieldIssue> details = ex.getParameterValidationResults().stream()
                .map(result -> {
                    String paramName = result.getMethodParameter().getParameterName();
                    String field = paramName != null ? paramName : "parameter";
                    String issue = result.getResolvableErrors().stream()
                            .findFirst()
                            .map(err -> err.getDefaultMessage() != null ? err.getDefaultMessage() : "Dữ liệu không hợp lệ")
                            .orElse("Dữ liệu không hợp lệ");
                    return new ApiErrorResponse.FieldIssue(field, issue);
                })
                .toList();
        return buildResponse(HttpStatus.BAD_REQUEST, "ERR-001", "Dữ liệu đầu vào không hợp lệ", details);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParam(MissingServletRequestParameterException ex) {
        List<ApiErrorResponse.FieldIssue> details = List.of(
                new ApiErrorResponse.FieldIssue(ex.getParameterName(), "Thiếu tham số bắt buộc")
        );
        return buildResponse(HttpStatus.BAD_REQUEST, "ERR-001", "Dữ liệu đầu vào không hợp lệ", details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableJson(HttpMessageNotReadableException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, "ERR-001", "Định dạng dữ liệu JSON không hợp lệ", List.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, "ERR-002", ex.getMessage(), List.of());
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateResource(DuplicateResourceException ex) {
        List<ApiErrorResponse.FieldIssue> details = List.of(
                new ApiErrorResponse.FieldIssue(ex.getField(), ex.getMessage())
        );
        return buildResponse(HttpStatus.CONFLICT, "ERR-001", ex.getMessage(), details);
    }

    @ExceptionHandler(ScheduleConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleScheduleConflict(ScheduleConflictException ex) {
        List<ApiErrorResponse.FieldIssue> details = List.of(
                new ApiErrorResponse.FieldIssue(ex.getField(), ex.getMessage())
        );
        return buildResponse(HttpStatus.CONFLICT, "ERR-009", ex.getMessage(), details);
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessValidation(BusinessValidationException ex) {
        List<ApiErrorResponse.FieldIssue> details = List.of(
                new ApiErrorResponse.FieldIssue(ex.getField(), ex.getMessage())
        );
        return buildResponse(HttpStatus.BAD_REQUEST, "ERR-001", "Dữ liệu đầu vào không hợp lệ", details);
    }

    @ExceptionHandler({ForbiddenException.class, AccessDeniedException.class})
    public ResponseEntity<ApiErrorResponse> handleForbidden(Exception ex) {
        String message = ex instanceof ForbiddenException
                ? ex.getMessage()
                : "Bạn không có quyền truy cập tài nguyên này";
        return buildResponse(HttpStatus.FORBIDDEN, "ERR-003", message, List.of());
    }

    @ExceptionHandler({UnauthorizedException.class, AuthenticationException.class})
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(Exception ex) {
        String message = ex instanceof UnauthorizedException
                ? ex.getMessage()
                : "Chưa xác thực người dùng";
        return buildResponse(HttpStatus.UNAUTHORIZED, "ERR-004", message, List.of());
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleDataAccess(DataAccessException ex) {
        String traceId = UUID.randomUUID().toString();
        log.error("Database error [traceId={}]", traceId, ex);
        return buildResponseWithTraceId(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "ERR-010",
                "Lỗi hệ thống cơ sở dữ liệu, vui lòng thử lại sau",
                List.of(),
                traceId
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGenericException(Exception ex) {
        String traceId = UUID.randomUUID().toString();
        log.error("Unhandled error [traceId={}]", traceId, ex);
        return buildResponseWithTraceId(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "ERR-010",
                "Đã xảy ra lỗi hệ thống, vui lòng thử lại sau",
                List.of(),
                traceId
        );
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message,
            List<ApiErrorResponse.FieldIssue> details
    ) {
        return buildResponseWithTraceId(status, code, message, details, UUID.randomUUID().toString());
    }

    private ResponseEntity<ApiErrorResponse> buildResponseWithTraceId(
            HttpStatus status,
            String code,
            String message,
            List<ApiErrorResponse.FieldIssue> details,
            String traceId
    ) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(code, message, details, traceId));
    }

    private String extractLeafPropertyName(String propertyPath) {
        if (propertyPath == null || propertyPath.isBlank()) {
            return "field";
        }
        int lastDot = propertyPath.lastIndexOf('.');
        return lastDot >= 0 && lastDot < propertyPath.length() - 1
                ? propertyPath.substring(lastDot + 1)
                : propertyPath;
    }
}

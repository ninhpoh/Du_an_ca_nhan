package com.backend.common.exception;

import java.util.List;

public record ApiErrorResponse(
        String code,
        String message,
        List<FieldIssue> details,
        String traceId
) {
    public record FieldIssue(String field, String issue) {
    }
}

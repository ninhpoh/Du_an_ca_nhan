package com.backend.common.exception;

import java.util.List;
import lombok.Getter;

@Getter
public class AiSchemaValidationException extends RuntimeException {

    private final String errorCode = "ERR-006";
    private final List<ApiErrorResponse.FieldIssue> details;

    public AiSchemaValidationException(String message, List<ApiErrorResponse.FieldIssue> details) {
        super(message);
        this.details = details == null ? List.of() : List.copyOf(details);
    }

    public AiSchemaValidationException(
            String message,
            List<ApiErrorResponse.FieldIssue> details,
            Throwable cause
    ) {
        super(message, cause);
        this.details = details == null ? List.of() : List.copyOf(details);
    }
}

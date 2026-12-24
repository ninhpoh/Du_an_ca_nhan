package com.backend.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class GeocodingException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    public GeocodingException(HttpStatus httpStatus, String message) {
        super(message);
        this.errorCode = "ERR-007";
        this.httpStatus = httpStatus;
    }

    public GeocodingException(HttpStatus httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "ERR-007";
        this.httpStatus = httpStatus;
    }
}

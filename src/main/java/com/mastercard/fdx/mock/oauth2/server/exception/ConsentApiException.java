package com.mastercard.fdx.mock.oauth2.server.exception;

import org.springframework.http.HttpStatus;

public class ConsentApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ConsentApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}

package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public abstract class BankingException extends RuntimeException {

    private final String errorCode;
    private final String title;
    private final HttpStatus httpStatus;

    protected BankingException(String errorCode, String title, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.title = title;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getTitle() {
        return title;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}

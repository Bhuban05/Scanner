package com.example.Scanner.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class for errors that map to an HTTP status. New error types extend this class;
 * GlobalExceptionHandler already handles them, so it never needs to change (Open/Closed).
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}

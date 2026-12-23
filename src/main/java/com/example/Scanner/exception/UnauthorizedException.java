package com.example.Scanner.exception;

import org.springframework.http.HttpStatus;

/** Credentials or tokens are missing, invalid or expired. */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}

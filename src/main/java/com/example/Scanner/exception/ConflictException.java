package com.example.Scanner.exception;

import org.springframework.http.HttpStatus;

/** The request conflicts with existing data, e.g. a duplicate username. */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}

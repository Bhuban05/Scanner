package com.example.Scanner.exception;

import org.springframework.http.HttpStatus;

/** The requested resource does not exist. */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }

    public static ResourceNotFoundException of(String what) {
        return new ResourceNotFoundException(what + " not found");
    }
}

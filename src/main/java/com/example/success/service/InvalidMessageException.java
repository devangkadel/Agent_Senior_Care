package com.example.success.service;

/** The message passed bean validation but has no usable text once cleaned. */
public class InvalidMessageException extends RuntimeException {

    public InvalidMessageException(String message) {
        super(message);
    }
}

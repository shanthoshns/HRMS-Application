package com.meganar.hrms.exception;

/** Thrown when a request is well-formed but not valid for the current state. */
public class InvalidOperationException extends RuntimeException {

    public InvalidOperationException(String message) {
        super(message);
    }
}

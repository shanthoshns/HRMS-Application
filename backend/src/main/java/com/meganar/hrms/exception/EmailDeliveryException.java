package com.meganar.hrms.exception;

/**
 * Raised when a message could not be handed to the mail server.
 *
 * Deliberately NOT fatal to account provisioning: the employee and their login already
 * exist by the time the email is attempted, so the caller catches this, logs it, and
 * returns a warning telling HR to resend the credentials.
 */
public class EmailDeliveryException extends RuntimeException {

    public EmailDeliveryException(String message) {
        super(message);
    }

    public EmailDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
